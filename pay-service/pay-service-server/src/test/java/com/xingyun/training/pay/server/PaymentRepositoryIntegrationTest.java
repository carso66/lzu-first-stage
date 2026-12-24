package com.xingyun.training.pay.server;

import com.xingyun.training.pay.common.api.ErrorCode;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.model.PaymentStatus;
import com.xingyun.training.pay.domain.model.payment.Payment;
import com.xingyun.training.pay.domain.repository.PaymentRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Arrays;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * 在独立 H2 中运行真实支付仓储，验证保存、一订单一支付单唯一约束、条件状态更新，
 * 以及 FOR UPDATE 由真实可写外层事务持有并在提交/回滚后才释放。
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:w3_payment_repository_test;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE;LOCK_TIMEOUT=10000",
        "spring.cloud.nacos.discovery.enabled=false",
        "spring.cloud.nacos.config.enabled=false"
})
@Import(OrderRepositoryIntegrationTest.SqlCaptureConfiguration.class)
class PaymentRepositoryIntegrationTest {
    @Autowired private PaymentRepository payments;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private PlatformTransactionManager transactionManager;
    @Autowired private OrderRepositoryIntegrationTest.SqlRecorder sql;

    private ExecutorService workers;
    private CountDownLatch holderLocked;
    private CountDownLatch releaseHolder;

    /** 不使用测试外层事务：行锁必须由工作线程自己的真实事务持有。 */
    @BeforeEach
    void setUp() {
        jdbc.update("DELETE FROM payment");
        workers = Executors.newFixedThreadPool(2);
        holderLocked = new CountDownLatch(1);
        releaseHolder = new CountDownLatch(1);
        sql.clear();
    }

    /** 断言失败也先释放等待持锁方的 latch，等待线程退出后再清理数据。 */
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
            jdbc.update("DELETE FROM payment");
            sql.stop();
        }
    }

    /** 支付单完整入库并回填元数据；两种无锁查询都按唯一业务键恢复全部字段。 */
    @Test
    void savesBackfillsAndFindsPaymentByPaymentNoAndOrderNo() {
        Payment payment = payment("PAY-ONE", "ORD-ONE", PaymentStatus.INIT, "ORD-ONE");
        long before = System.currentTimeMillis();

        Payment saved = payments.save(payment);

        long after = System.currentTimeMillis();
        assertSame(payment, saved);
        assertTrue(saved.getId() > 0);
        assertTrue(saved.getCreatedAt() >= before && saved.getCreatedAt() <= after);
        assertEquals(saved.getCreatedAt(), saved.getUpdatedAt());
        assertEquals(0, saved.getVersion());
        assertEquals(3998L, jdbc.queryForObject("SELECT amount FROM payment WHERE id=?", Long.class, saved.getId()));
        assertEquals("INIT", jdbc.queryForObject("SELECT status FROM payment WHERE id=?", String.class, saved.getId()));
        assertEquals(PaymentStatus.INIT, payments.findByPaymentNo("PAY-ONE").orElseThrow().getStatus());
        assertEquals(saved, payments.findByPaymentNo("PAY-ONE").orElseThrow());
        assertEquals(saved, payments.findByOrderNo("ORD-ONE").orElseThrow());
        // 重新读取并逐字段对账，确认两条查询从数据库恢复的是同一份快照。
        Payment loaded = payments.findByOrderNo("ORD-ONE").orElseThrow();
        assertEquals(saved.getId(), loaded.getId());
        assertEquals("PAY-ONE", loaded.getPaymentNo());
        assertEquals("ORD-ONE", loaded.getOrderNo());
        assertEquals(saved.getAmount(), loaded.getAmount());
        assertEquals(saved.getIdempotentKey(), loaded.getIdempotentKey());
        assertEquals(saved.getCreatedAt(), loaded.getCreatedAt());
        assertEquals(saved.getUpdatedAt(), loaded.getUpdatedAt());
        assertEquals(saved.getVersion(), loaded.getVersion());

        Payment noKey = payment("PAY-NOKEY", "ORD-NOKEY", PaymentStatus.INIT, null);
        payments.save(noKey);
        assertEquals(null, payments.findByPaymentNo("PAY-NOKEY").orElseThrow().getIdempotentKey());
        assertEquals(null, payments.findByOrderNo("ORD-NOKEY").orElseThrow().getIdempotentKey());
    }

    /** 不存在是空结果；null/空白/超长编号在 SQL 前拒绝，绝不查全表。 */
    @Test
    void returnsEmptyForMissingPaymentAndRejectsInvalidNumbersWithoutSql() {
        assertTrue(payments.findByPaymentNo("PAY-NONE").isEmpty());
        assertTrue(payments.findByOrderNo("ORD-NONE").isEmpty());
        assertEquals(2, sql.selects().size());
        sql.clear();

        for (String invalid : Arrays.asList(null, "", "   ", "x".repeat(65))) {
            assertCode(ErrorCode.PARAM_ERROR, () -> payments.findByPaymentNo(invalid));
            assertCode(ErrorCode.PARAM_ERROR, () -> payments.findByOrderNo(invalid));
            assertCode(ErrorCode.PARAM_ERROR, () -> payments.markSuccessIfInit(invalid));
            assertCode(ErrorCode.PARAM_ERROR, () -> payments.findByPaymentNoForUpdate(invalid));
        }
        assertTrue(sql.statements().isEmpty());
    }

    /** 两个唯一约束都由数据库兜底并原样抛出，仓储不吞异常或替换已有支付单。 */
    @Test
    void propagatesBothUniqueConstraintViolationsWithoutOverwritingExistingPayment() {
        Payment first = payments.save(payment("PAY-UNIQUE", "ORD-UNIQUE", PaymentStatus.INIT, "ORD-UNIQUE"));

        assertThrows(DataIntegrityViolationException.class,
                () -> payments.save(payment("PAY-OTHER", "ORD-UNIQUE", PaymentStatus.INIT, "ORD-UNIQUE")));
        assertThrows(DataIntegrityViolationException.class,
                () -> payments.save(payment("PAY-UNIQUE", "ORD-OTHER", PaymentStatus.INIT, "ORD-OTHER")));

        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM payment", Integer.class));
        Payment loaded = payments.findByOrderNo("ORD-UNIQUE").orElseThrow();
        assertEquals(first.getId(), loaded.getId());
        assertEquals("PAY-UNIQUE", loaded.getPaymentNo());
        assertEquals("ORD-UNIQUE", loaded.getOrderNo());
        assertEquals("ORD-UNIQUE", loaded.getIdempotentKey());
    }

    /** INIT 只能成功流转一次；版本自增一次，第二次调用不重复更新。 */
    @Test
    void marksInitPaymentSuccessExactlyOnce() {
        Payment saved = payments.save(payment("PAY-MARK", "ORD-MARK", PaymentStatus.INIT, "ORD-MARK"));
        long before = System.currentTimeMillis();

        assertTrue(payments.markSuccessIfInit("PAY-MARK"));

        long after = System.currentTimeMillis();
        Payment success = payments.findByPaymentNo("PAY-MARK").orElseThrow();
        assertEquals(PaymentStatus.SUCCESS, success.getStatus());
        assertEquals(1, success.getVersion());
        assertEquals(saved.getCreatedAt(), success.getCreatedAt());
        assertTrue(success.getUpdatedAt() >= before && success.getUpdatedAt() <= after);
        assertTrue(success.getUpdatedAt() >= success.getCreatedAt());
        assertFalse(payments.markSuccessIfInit("PAY-MARK"));
        Payment afterSecondCall = payments.findByPaymentNo("PAY-MARK").orElseThrow();
        assertEquals(PaymentStatus.SUCCESS, afterSecondCall.getStatus());
        assertEquals(1, afterSecondCall.getVersion());
        assertEquals(success.getUpdatedAt(), afterSecondCall.getUpdatedAt());
        assertFalse(payments.markSuccessIfInit("PAY-MISSING"));
    }

    /** FAILED/SUCCESS 和非存在单都不满足 INIT 条件，不能改写状态或版本。 */
    @Test
    void doesNotTouchNonInitOrMissingPayments() {
        payments.save(payment("PAY-FAILED", "ORD-FAILED", PaymentStatus.FAILED, "ORD-FAILED"));
        payments.save(payment("PAY-SUCCESS", "ORD-SUCCESS", PaymentStatus.SUCCESS, "ORD-SUCCESS"));

        assertFalse(payments.markSuccessIfInit("PAY-FAILED"));
        assertFalse(payments.markSuccessIfInit("PAY-SUCCESS"));
        Payment failed = payments.findByPaymentNo("PAY-FAILED").orElseThrow();
        Payment success = payments.findByPaymentNo("PAY-SUCCESS").orElseThrow();
        assertEquals(PaymentStatus.FAILED, failed.getStatus());
        assertEquals(PaymentStatus.SUCCESS, success.getStatus());
        assertEquals(0, failed.getVersion());
        assertEquals(0, success.getVersion());
        sql.clear();
        assertCode(ErrorCode.PARAM_ERROR, () -> payments.markSuccessIfInit(" "));
        assertTrue(sql.statements().isEmpty());
    }

    /** 真实事务内锁查询只发一条 SELECT ... FOR UPDATE；返回字段完整且未锁其他表。 */
    @Test
    void findsForUpdateInsideWritableTransactionWithSingleLockingSelect() {
        Payment saved = payments.save(payment("PAY-LOCK", "ORD-LOCK", PaymentStatus.INIT, "ORD-LOCK"));
        sql.clear();

        Payment locked = transaction().execute(status ->
                payments.findByPaymentNoForUpdate("PAY-LOCK").orElseThrow());

        assertEquals(saved, locked);
        assertEquals(1, sql.selects().size());
        String statement = sql.selects().getFirst();
        assertTrue(statement.startsWith("select "));
        assertTrue(statement.contains("from payment"));
        assertTrue(statement.contains("?"));
        assertTrue(statement.endsWith(" for update"));
        assertTrue(!statement.contains(" join "));
    }

    /** 不存在返回 empty 并只执行一条锁查询，不伪造支付单。 */
    @Test
    void returnsEmptyForMissingLockedPayment() {
        assertTrue(Boolean.TRUE.equals(transaction().execute(status ->
                payments.findByPaymentNoForUpdate("PAY-NONE").isEmpty())));
        assertEquals(1, sql.selects().size());
    }

    /** 自动提交中 FOR UPDATE 无法保住锁，在发 SQL 前必须拒绝。 */
    @Test
    void rejectsForUpdateOutsideTransactionWithoutSql() {
        payments.save(payment("PAY-NOTX", "ORD-NOTX", PaymentStatus.INIT, "ORD-NOTX"));
        sql.clear();

        assertCode(ErrorCode.INTERNAL_ERROR, () -> payments.findByPaymentNoForUpdate("PAY-NOTX"));

        assertTrue(sql.statements().isEmpty());
    }

    /** 只读事务也不能作为状态写入关键区，不依赖 H2 是否真正执行只读提示。 */
    @Test
    void rejectsForUpdateInReadOnlyTransactionWithoutSql() {
        payments.save(payment("PAY-RO", "ORD-RO", PaymentStatus.INIT, "ORD-RO"));
        sql.clear();
        TransactionTemplate readOnly = transaction();
        readOnly.setReadOnly(true);

        readOnly.executeWithoutResult(status ->
                assertCode(ErrorCode.INTERNAL_ERROR, () -> payments.findByPaymentNoForUpdate("PAY-RO")));

        assertTrue(sql.statements().isEmpty());
    }

    /**
     * 第一个事务 SELECT 后不结束，第二连接会真实等待同一行的锁；只有提交/回滚后才可读取。
     * 通过 H2 BLOCKER_ID 确认数据库层阻塞，不用固定 sleep 或调用顺序冒充锁证明。
     */
    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void holdsRowLockUntilOuterTransactionCommitsOrRollsBack(boolean rollback) throws Exception {
        payments.save(payment("PAY-WAIT", "ORD-WAIT", PaymentStatus.INIT, "ORD-WAIT"));
        sql.clear();
        AtomicInteger holderSession = new AtomicInteger();
        AtomicInteger waiterSession = new AtomicInteger();
        CountDownLatch waiterStarted = new CountDownLatch(1);

        Future<?> holder = workers.submit(() -> transaction().executeWithoutResult(status -> {
            holderSession.set(jdbc.queryForObject("SELECT SESSION_ID()", Integer.class));
            Payment loaded = payments.findByPaymentNoForUpdate("PAY-WAIT").orElseThrow();
            assertEquals(PaymentStatus.INIT, loaded.getStatus());
            assertTrue(payments.markSuccessIfInit("PAY-WAIT"));
            holderLocked.countDown();
            await(releaseHolder);
            if (rollback) {
                status.setRollbackOnly();
            }
        }));
        await(holderLocked);

        Future<Payment> waiter = workers.submit(() -> transaction().execute(status -> {
            waiterSession.set(jdbc.queryForObject("SELECT SESSION_ID()", Integer.class));
            waiterStarted.countDown();
            return payments.findByPaymentNoForUpdate("PAY-WAIT").orElseThrow();
        }));
        await(waiterStarted);
        assertNotEquals(holderSession.get(), waiterSession.get());
        awaitDatabaseBlock(waiterSession.get(), holderSession.get());
        assertFalse(waiter.isDone(), "持锁外层事务结束前，第二事务不能完成锁读取");

        releaseHolder.countDown();
        holder.get(5, TimeUnit.SECONDS);
        Payment loaded = waiter.get(5, TimeUnit.SECONDS);
        PaymentStatus expected = rollback ? PaymentStatus.INIT : PaymentStatus.SUCCESS;
        assertEquals(expected, loaded.getStatus());
        assertEquals(rollback ? 0 : 1, loaded.getVersion());
        assertEquals(expected, payments.findByPaymentNo("PAY-WAIT").orElseThrow().getStatus());
    }

    /** 构造固定字段的支付单测试夹具，便于两根查询逐字段比较。 */
    private Payment payment(String paymentNo, String orderNo, PaymentStatus status, String idempotentKey) {
        Payment payment = new Payment();
        payment.setPaymentNo(paymentNo);
        payment.setOrderNo(orderNo);
        payment.setAmount(3998L);
        payment.setStatus(status);
        payment.setIdempotentKey(idempotentKey);
        return payment;
    }

    /** 每次调用都在当前线程开启独立真实事务，测试本身不包 @Transactional。 */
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

    /** 轮询 H2 会话真实 BLOCKER_ID，确认第二连接确实在等待第一事务持有的行锁。 */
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
        fail("H2 未观察到第二事务等待付款行锁");
    }

    private void assertCode(ErrorCode expected, Runnable action) {
        assertEquals(expected.getCode(), assertThrows(BizException.class, action::run).getCode());
    }
}
