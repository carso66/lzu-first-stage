package com.xingyun.training.product.server;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.ability.user.SellerIdentity;
import com.xingyun.training.product.domain.aggregate.category.repository.CategoryRepository;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.domain.aggregate.product.repository.ProductRepository;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import com.xingyun.training.product.domain.service.CategoryDomainService;
import com.xingyun.training.product.domain.service.ProductDomainService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 独立H2中用两个线程、两个真实事务验证商品行锁，不使用外层测试事务或Mock锁。
 * 测试夹具直接更新状态只为证明仓储锁语义，不冒充尚未实现的上下架/扣库存业务验收。
 *
 * @author 训练项目组
 * @date 2026-12-21
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:w2_product_row_lock_test;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE;LOCK_TIMEOUT=10000",
        "spring.cloud.nacos.discovery.enabled=false",
        "spring.cloud.nacos.config.enabled=false"
})
@Import(ProductPagePersistenceIntegrationTest.SqlCaptureConfiguration.class)
class ProductRowLockIntegrationTest {
    private static final SellerIdentity SELLER = SellerIdentity.of(10L, 200L);
    @Autowired private ProductRepository products;
    @Autowired private CategoryRepository categories;
    @Autowired private PlatformTransactionManager transactionManager;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private ProductPagePersistenceIntegrationTest.SqlRecorder sql;
    private ExecutorService workers;
    private CountDownLatch holderLocked;
    private CountDownLatch releaseHolder;
    private final AtomicInteger holderSession = new AtomicInteger();
    private Product first;
    private Product second;

    /** 主线程先提交夹具，工作线程才能在独立连接中读到同一行。 */
    @BeforeEach
    void setUp() {
        assertFalse(TransactionSynchronizationManager.isActualTransactionActive());
        workers = Executors.newFixedThreadPool(2);
        holderLocked = new CountDownLatch(1);
        releaseHolder = new CountDownLatch(1);
        holderSession.set(0);
        Category category = categories.save(CategoryDomainService.create("锁测试类目", null, 0));
        first = saveProduct("商品一", category);
        second = saveProduct("商品二", category);
        sql.clear();
    }

    /** 即使断言失败也释放持锁线程，等待工作线程退出后才清数据，避免污染后续测试。 */
    @AfterEach
    void tearDown() throws InterruptedException {
        releaseHolder.countDown();
        workers.shutdown();
        try {
            if (!workers.awaitTermination(15, TimeUnit.SECONDS)) {
                workers.shutdownNow();
                assertTrue(workers.awaitTermination(5, TimeUnit.SECONDS), "测试工作线程未退出");
            }
        } finally {
            sql.stop();
            jdbc.update("DELETE FROM sku");
            jdbc.update("DELETE FROM product");
            jdbc.update("DELETE FROM category");
        }
    }

    /** 锁读取只执行一条主表SQL，不附带写入、SKU或类目读取；元数据完整。 */
    @Test
    void locksAndMapsMainSnapshotUsingSingleBoundSelect() {
        Product loaded = transaction().execute(status -> products.findByIdForUpdate(first.getId()).orElseThrow());
        assertNotNull(loaded);
        assertEquals(first.getId(), loaded.getId());
        assertEquals(first.getName(), loaded.getName());
        assertEquals(first.getSellerId(), loaded.getSellerId());
        assertEquals(first.getCategoryId(), loaded.getCategoryId());
        assertEquals(first.getStatus(), loaded.getStatus());
        assertEquals(first.getAttributes(), loaded.getAttributes());
        assertEquals(first.getCreatedAt(), loaded.getCreatedAt());
        assertEquals(first.getUpdatedAt(), loaded.getUpdatedAt());
        assertEquals(first.getVersion(), loaded.getVersion());
        assertTrue(loaded.getSkus().isEmpty());
        assertEquals(1, sql.selects().size());
        String statement = sql.selects().getFirst();
        assertTrue(statement.contains("from product"));
        assertTrue(statement.contains("?"));
        assertTrue(statement.endsWith("for update"));
        assertFalse(statement.contains(" join "));
    }

    /** 不存在返回empty，不伪造商品；不承诺不存在的商品编号也有互斥保护。 */
    @Test
    void returnsEmptyForMissingProduct() {
        assertTrue(Boolean.TRUE.equals(transaction().execute(status ->
                products.findByIdForUpdate(Long.MAX_VALUE).isEmpty())));
        assertEquals(1, sql.selects().size());
    }

    /** 自动提交中的FOR UPDATE会立刻释放，必须在发SQL前拒绝这种错误用法。 */
    @Test
    void rejectsOutsideTransactionWithoutSql() {
        assertCode(ErrorCode.INTERNAL_ERROR, () -> products.findByIdForUpdate(first.getId()));
        assertTrue(sql.selects().isEmpty());
    }

    /** 只读事务不能被当作状态写入关键区，不能依赖H2是否严格执行readOnly提示。 */
    @Test
    void rejectsReadOnlyTransactionWithoutSql() {
        TransactionTemplate readOnly = transaction();
        readOnly.setReadOnly(true);
        readOnly.executeWithoutResult(status ->
                assertCode(ErrorCode.INTERNAL_ERROR, () -> products.findByIdForUpdate(first.getId())));
        assertTrue(sql.selects().isEmpty());
    }

    /** 非法编号不允许生成无条件锁查询；无事务也不改变参数错误优先级。 */
    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {0L, -1L})
    void rejectsInvalidIdWithoutSql(Long id) {
        assertCode(ErrorCode.PARAM_ERROR, () -> products.findByIdForUpdate(id));
        assertTrue(sql.selects().isEmpty());
    }

    /** 损坏数据通过锁端口仍明确500；事务回滚后行锁释放，不妨碍下一次正常读取。 */
    @Test
    void propagatesCorruptDataAndReleasesOnRollback() {
        jdbc.update("UPDATE product SET attributes='[]' WHERE id=?", first.getId());
        assertCode(ErrorCode.INTERNAL_ERROR, () -> transaction().executeWithoutResult(status ->
                products.findByIdForUpdate(first.getId())));
        jdbc.update("UPDATE product SET attributes='{}' WHERE id=?", first.getId());
        assertNotNull(transaction().execute(status -> products.findByIdForUpdate(first.getId()).orElseThrow()));
    }

    /**
     * 在持锁方法已经返回但外层事务未结束时，第二事务必须确实被数据库阻塞。
     * 提交后读到新状态，回滚后读到原状态；不是用线程sleep或方法调用顺序冒充锁证据。
     */
    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void waitsUntilOuterTransactionCompletesThenReadsCommittedState(boolean rollback) throws Exception {
        Future<?> holder = holdFirstRow(rollback);
        await(holderLocked);
        AtomicInteger waiterSession = new AtomicInteger();
        CountDownLatch waiterStarted = new CountDownLatch(1);
        Future<Product> waiter = workers.submit(() -> transaction().execute(status -> {
            waiterSession.set(jdbc.queryForObject("SELECT SESSION_ID()", Integer.class));
            waiterStarted.countDown();
            return products.findByIdForUpdate(first.getId()).orElseThrow();
        }));
        await(waiterStarted);
        assertNotEquals(holderSession.get(), waiterSession.get());
        awaitDatabaseBlock(waiterSession.get(), holderSession.get());
        assertFalse(waiter.isDone(), "持锁外层事务结束前，第二事务不能完成锁读取");

        releaseHolder.countDown();
        holder.get(5, TimeUnit.SECONDS);
        Product loaded = waiter.get(5, TimeUnit.SECONDS);
        assertEquals(rollback ? ProductStatus.DRAFT : ProductStatus.OFF, loaded.getStatus());
        assertEquals(loaded.getStatus(), products.findById(first.getId()).orElseThrow().getStatus());
        assertEquals(first.getAttributes(), loaded.getAttributes());
        assertEquals(first.getSellerId(), loaded.getSellerId());
        assertEquals(first.getVersion(), loaded.getVersion());
    }

    /** 持锁方没有执行任何UPDATE，也必须阻塞同一行，防止仅靠UPDATE附带的锁令测试假通过。 */
    @Test
    void selectAloneHoldsLockUntilCallerTransactionEnds() throws Exception {
        Future<?> holder = holdFirstRow(false, false);
        await(holderLocked);
        AtomicInteger waiterSession = new AtomicInteger();
        CountDownLatch waiterStarted = new CountDownLatch(1);
        Future<Product> waiter = workers.submit(() -> transaction().execute(status -> {
            waiterSession.set(jdbc.queryForObject("SELECT SESSION_ID()", Integer.class));
            waiterStarted.countDown();
            return products.findByIdForUpdate(first.getId()).orElseThrow();
        }));
        await(waiterStarted);
        awaitDatabaseBlock(waiterSession.get(), holderSession.get());
        assertFalse(waiter.isDone());
        releaseHolder.countDown();
        holder.get(5, TimeUnit.SECONDS);
        assertEquals(ProductStatus.DRAFT, waiter.get(5, TimeUnit.SECONDS).getStatus());
    }

    /** 同一商品行被锁不应把另一商品也锁住，避免将全表锁误认为行锁。 */
    @Test
    void allowsAnotherProductWhileFirstRowIsLocked() throws Exception {
        Future<?> holder = holdFirstRow(false);
        await(holderLocked);
        Future<Product> independent = workers.submit(() -> transaction().execute(status -> {
            Product loaded = products.findByIdForUpdate(second.getId()).orElseThrow();
            products.updateStatus(second.getId(), ProductStatus.ON);
            return loaded;
        }));
        assertEquals(second.getId(), independent.get(5, TimeUnit.SECONDS).getId());
        assertEquals(1, releaseHolder.getCount());
        assertFalse(holder.isDone());
        assertEquals(ProductStatus.ON, products.findById(second.getId()).orElseThrow().getStatus());
        releaseHolder.countDown();
        holder.get(5, TimeUnit.SECONDS);
    }

    /** 测试事务显式持有商品一，更新后等待主线程放行；端口本身不能提前提交。 */
    private Future<?> holdFirstRow(boolean rollback) {
        return holdFirstRow(rollback, true);
    }

    /** 可选是否写状态，以独立验证SELECT本身就能持锁，而非只验证UPDATE的隐式锁。 */
    private Future<?> holdFirstRow(boolean rollback, boolean changeState) {
        return workers.submit(() -> transaction().executeWithoutResult(status -> {
            holderSession.set(jdbc.queryForObject("SELECT SESSION_ID()", Integer.class));
            Product loaded = products.findByIdForUpdate(first.getId()).orElseThrow();
            assertEquals(ProductStatus.DRAFT, loaded.getStatus());
            if (changeState) {
                products.updateStatus(first.getId(), ProductStatus.OFF);
            }
            holderLocked.countDown();
            await(releaseHolder);
            if (rollback) {
                status.setRollbackOnly();
            }
        }));
    }

    /**
     * 轮询H2会话的真实BLOCKER_ID，确认第二连接已执行到等待数据库锁的阶段。
     * 短暂停顿只用于轮询间隔，不以固定等待时间推断“有锁”；此辅助方法仅用于H2测试。
     */
    private void awaitDatabaseBlock(int waitingSession, int blockingSession) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (System.nanoTime() < deadline) {
            Integer blocked = jdbc.queryForObject("SELECT COUNT(*) FROM INFORMATION_SCHEMA.SESSIONS "
                    + "WHERE SESSION_ID=? AND BLOCKER_ID=?", Integer.class, waitingSession, blockingSession);
            if (blocked != null && blocked == 1) {
                return;
            }
            Thread.sleep(10);
        }
        fail("H2未观察到第二事务等待指定商品行锁");
    }

    /** 无外层测试事务，每次调用都由真实事务管理器在当前线程开启独立事务。 */
    private TransactionTemplate transaction() {
        return new TransactionTemplate(transactionManager);
    }

    private void await(CountDownLatch latch) {
        try {
            assertTrue(latch.await(8, TimeUnit.SECONDS), "测试线程同步超时");
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new AssertionError("测试线程被中断", exception);
        }
    }

    private Product saveProduct(String name, Category category) {
        return products.save(ProductDomainService.create(name, category, SELLER, Map.of("面料", "棉"),
                List.of(ProductDomainService.createSku(null, 1L, 1, 1)), List.of()));
    }

    private void assertCode(ErrorCode code, Runnable action) {
        assertEquals(code.getCode(), assertThrows(BizException.class, action::run).getCode());
    }
}
