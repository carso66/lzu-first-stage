package com.xingyun.training.product.server;

import com.sun.net.httpserver.HttpServer;
import com.xingyun.training.product.application.facade.cmd.ProductCmdFacade;
import com.xingyun.training.product.application.facade.query.ProductQueryFacade;
import com.xingyun.training.product.application.security.UserContext;
import com.xingyun.training.product.client.request.StockDeductRequest;
import com.xingyun.training.product.client.response.SkuResponse;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.LoginUser;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.ability.user.SellerIdentity;
import com.xingyun.training.product.domain.aggregate.category.repository.CategoryRepository;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import com.xingyun.training.product.domain.service.CategoryDomainService;
import com.xingyun.training.product.domain.service.ProductDomainService;
import com.xingyun.training.product.domain.service.TokenService;
import com.xingyun.training.product.infrastructure.db.repository.ProductRepositoryImpl;
import com.xingyun.training.product.infrastructure.db.repository.SkuRepositoryImpl;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * 内部SKU应用：真实Cmd事务、H2商品行锁与条件更新，验证10抢1和下架/扣减先后顺序。
 * 没有外层测试事务；上下文显式安装，不冒充入站HTTP或真实用户服务/Nacos联调。
 *
 * @author 训练项目组
 * @date 2026-12-21
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:w2_product_stock_application_test;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE;LOCK_TIMEOUT=15000",
        "spring.cloud.nacos.discovery.enabled=false",
        "spring.cloud.nacos.config.enabled=false"
})
@Import(ProductPagePersistenceIntegrationTest.SqlCaptureConfiguration.class)
class ProductStockApplicationIntegrationTest {
    private static final AtomicInteger IDENTITY_CALLS = new AtomicInteger();
    private static final ExecutorService NETWORK = Executors.newCachedThreadPool();
    private static final HttpServer UPSTREAM = startUpstream();
    private static final LoginUser BUYER = new LoginUser(90L, 888L, "BUYER", "买家");
    private static final LoginUser SELLER = new LoginUser(10L, 999L, "SELLER", "卖家");
    @Autowired private ProductCmdFacade cmd;
    @Autowired private ProductQueryFacade query;
    @Autowired private CategoryRepository categories;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private TokenService tokens;
    @Autowired private ProductPagePersistenceIntegrationTest.SqlRecorder sql;
    /** 默认真实执行，只对写完之后的故障/暂停点插桩，不Mock锁、事务或更新结果。 */
    @SpyBean private ProductRepositoryImpl products;
    @SpyBean private SkuRepositoryImpl skus;
    private Product product;
    private Sku target;
    private Sku other;
    private String sellerAuthorization;

    @DynamicPropertySource
    static void userUrl(DynamicPropertyRegistry registry) {
        registry.add("app.user-service.url", () -> "http://127.0.0.1:" + UPSTREAM.getAddress().getPort());
    }

    /** 夹具在事务外提交，真实编号/表/条件语句参与；商品已ON，目标库存3，其他规格7。 */
    @BeforeEach
    void setUp() {
        clearContexts();
        clearDatabase();
        IDENTITY_CALLS.set(0);
        Category category = categories.save(CategoryDomainService.create("T恤", null, 0));
        product = ProductDomainService.create("商品", category, SellerIdentity.of(10L, 200L), null,
                List.of(ProductDomainService.createSku(null, 0L, 3, 1)), List.of());
        product.setStatus(ProductStatus.ON);
        product = products.save(product);
        target = saveSku(3);
        other = saveSku(7);
        sellerAuthorization = "Bearer " + tokens.issue(SELLER);
        UserContext.set(BUYER);
        clearInvocations(products, skus);
        sql.clear();
        assertTrue(AopUtils.isAopProxy(cmd));
        assertFalse(TransactionSynchronizationManager.isActualTransactionActive());
    }

    @AfterEach
    void tearDown() {
        try {
            assertFalse(TransactionSynchronizationManager.isActualTransactionActive());
        } finally {
            clearContexts();
            sql.stop();
            clearDatabase();
        }
    }

    @AfterAll
    static void stopUpstream() {
        UPSTREAM.stop(0);
        NETWORK.shutdownNow();
    }

    /** 查询恰好两条SQL；买家上下文扣减可提交且不改其他字段，不请求用户身份或其他规格。 */
    @Test
    void commitsOnlyTargetStockAndQueryReflectsLatestSellability() {
        Map<String, Object> beforeProduct = mainRow();
        Map<String, Object> beforeTarget = skuRow(target.getId());
        Map<String, Object> beforeOther = skuRow(other.getId());
        sql.clear();
        SkuResponse initial = query.getSku(target.getId());
        assertTrue(initial.isSellable());
        assertEquals("ON", initial.getProductStatus());
        assertEquals(1, initial.getStatus());
        assertEquals(2, sql.selects().size());
        assertTrue(sql.selects().stream().noneMatch(statement -> statement.contains("for update")));
        assertTrue(cmd.deductStock(target.getId(), request(2)));
        assertEquals(1, query.getSku(target.getId()).getStock());
        assertTrue(cmd.deductStock(target.getId(), request(1)));
        assertCode(ErrorCode.STOCK_NOT_ENOUGH, () -> cmd.deductStock(target.getId(), request(1)));
        SkuResponse soldOut = query.getSku(target.getId());
        assertEquals(0, soldOut.getStock());
        assertFalse(soldOut.isSellable());
        Map<String, Object> after = skuRow(target.getId());
        after.put("stock", beforeTarget.get("stock"));
        after.put("updated_at", beforeTarget.get("updated_at"));
        assertEquals(beforeTarget, after);
        assertEquals(beforeOther, skuRow(other.getId()));
        assertEquals(beforeProduct, mainRow());
        assertEquals(0, IDENTITY_CALLS.get());
        verify(skus, never()).findByProductId(anyLong());
    }

    /** 不存在4201、坏关系500、商品/规格禁用403、余量不足4202，失败都不更改任何行。 */
    @ParameterizedTest
    @ValueSource(strings = {"missing-sku", "orphan", "OFF", "DRAFT", "disabled", "zero", "insufficient", "corrupt"})
    void rejectsExpectedFailuresWithoutAnyPartialWrite(String mode) {
        ErrorCode expected = switch (mode) {
            case "missing-sku" -> {
                jdbc.update("DELETE FROM sku WHERE id=?", target.getId());
                yield ErrorCode.SKU_NOT_FOUND;
            }
            case "orphan" -> {
                jdbc.update("DELETE FROM product WHERE id=?", product.getId());
                yield ErrorCode.INTERNAL_ERROR;
            }
            case "OFF", "DRAFT" -> {
                jdbc.update("UPDATE product SET status=? WHERE id=?", mode, product.getId());
                yield ErrorCode.FORBIDDEN;
            }
            case "disabled" -> {
                jdbc.update("UPDATE sku SET status=0 WHERE id=?", target.getId());
                yield ErrorCode.FORBIDDEN;
            }
            case "zero" -> {
                jdbc.update("UPDATE sku SET stock=0 WHERE id=?", target.getId());
                yield ErrorCode.STOCK_NOT_ENOUGH;
            }
            case "insufficient" -> ErrorCode.STOCK_NOT_ENOUGH;
            case "corrupt" -> {
                jdbc.update("UPDATE sku SET status=2 WHERE id=?", target.getId());
                yield ErrorCode.INTERNAL_ERROR;
            }
            default -> throw new AssertionError(mode);
        };
        List<Map<String, Object>> beforeProduct = jdbc.queryForList("SELECT * FROM product");
        List<Map<String, Object>> beforeSkus = jdbc.queryForList("SELECT * FROM sku ORDER BY id");
        assertCode(expected, () -> cmd.deductStock(target.getId(), request(mode.equals("insufficient") ? 4 : 1)));
        assertEquals(beforeProduct, jdbc.queryForList("SELECT * FROM product"));
        assertEquals(beforeSkus, jdbc.queryForList("SELECT * FROM sku ORDER BY id"));
        assertEquals(0, IDENTITY_CALLS.get());
    }

    /** 真实UPDATE发生后抛异常，事务内先观察库存变化，退出代理后确认库存和时间都回滚。 */
    @Test
    void rollsBackStockAfterActualConditionalUpdateThrows() {
        Map<String, Object> before = skuRow(target.getId());
        AtomicInteger writes = new AtomicInteger();
        doAnswer(invocation -> {
            assertTrue(TransactionSynchronizationManager.isActualTransactionActive());
            assertEquals(Boolean.TRUE, invocation.callRealMethod());
            writes.incrementAndGet();
            assertEquals(2, skuRow(target.getId()).get("stock"));
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }).when(skus).deductStock(target.getId(), 1);
        assertCode(ErrorCode.INTERNAL_ERROR, () -> cmd.deductStock(target.getId(), request(1)));
        assertEquals(1, writes.get());
        assertEquals(before, skuRow(target.getId()));
    }

    /** 十个独立线程通过真实Cmd代理各开事务，恰好1成功、9个4202，最终库存零。 */
    @Test
    void tenConcurrentBuyersCompeteForOneUnitWithoutOverselling() throws Exception {
        jdbc.update("UPDATE sku SET stock=1 WHERE id=?", target.getId());
        Map<String, Object> beforeOther = skuRow(other.getId());
        ExecutorService workers = Executors.newFixedThreadPool(10);
        CountDownLatch ready = new CountDownLatch(10);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(10);
        List<Future<Integer>> results = new ArrayList<>();
        try {
            for (int index = 0; index < 10; index++) {
                results.add(workers.submit(() -> {
                    UserContext.set(BUYER);
                    ready.countDown();
                    try {
                        await(start);
                        return invoke("deduct");
                    } finally {
                        clearContexts();
                        done.countDown();
                    }
                }));
            }
            await(ready);
            start.countDown();
            assertTrue(done.await(20, TimeUnit.SECONDS));
            int success = 0;
            int rejected = 0;
            for (Future<Integer> result : results) {
                int code = result.get(5, TimeUnit.SECONDS);
                if (code == 0) {
                    success++;
                } else {
                    assertEquals(ErrorCode.STOCK_NOT_ENOUGH.getCode(), code);
                    rejected++;
                }
            }
            assertEquals(1, success);
            assertEquals(9, rejected);
            assertEquals(0, skuRow(target.getId()).get("stock"));
            assertEquals(beforeOther, skuRow(other.getId()));
            assertEquals("ON", mainRow().get("status"));
            assertEquals(0, IDENTITY_CALLS.get());
        } finally {
            start.countDown();
            stopWorkers(workers);
        }
    }

    /**
     * 两个真实事务必须等待同一商品锁：下架先提交→扣减403，扣减先提交→先扣成功再下架。
     * 若持锁事务回滚，第二事务按未提交前的状态/库存继续；用H2 BLOCKER_ID证明实际阻塞。
     */
    @ParameterizedTest
    @MethodSource("orderedOperations")
    void ordersOffShelfAndStockDeductionThroughSameProductLock(boolean offFirst, boolean rollback) throws Exception {
        ExecutorService workers = Executors.newFixedThreadPool(2);
        CountDownLatch firstWritten = new CountDownLatch(1);
        CountDownLatch releaseFirst = new CountDownLatch(1);
        CountDownLatch secondAtLock = new CountDownLatch(1);
        AtomicInteger lockCalls = new AtomicInteger();
        AtomicInteger firstSession = new AtomicInteger();
        AtomicInteger secondSession = new AtomicInteger();
        doAnswer(invocation -> {
            int session = jdbc.queryForObject("SELECT SESSION_ID()", Integer.class);
            if (lockCalls.incrementAndGet() == 1) {
                firstSession.set(session);
            } else {
                secondSession.set(session);
                secondAtLock.countDown();
            }
            return invocation.callRealMethod();
        }).when(products).findByIdForUpdate(product.getId());
        if (offFirst) {
            doAnswer(invocation -> {
                invocation.callRealMethod();
                firstWritten.countDown();
                await(releaseFirst);
                if (rollback) {
                    throw new BizException(ErrorCode.INTERNAL_ERROR);
                }
                return null;
            }).when(products).updateStatus(product.getId(), ProductStatus.OFF);
        } else {
            doAnswer(invocation -> {
                Object result = invocation.callRealMethod();
                assertEquals(Boolean.TRUE, result);
                firstWritten.countDown();
                await(releaseFirst);
                if (rollback) {
                    throw new BizException(ErrorCode.INTERNAL_ERROR);
                }
                return result;
            }).when(skus).deductStock(target.getId(), 1);
        }
        try {
            Future<Integer> first = workers.submit(() -> invoke(offFirst ? "off" : "deduct"));
            await(firstWritten);
            Future<Integer> second = workers.submit(() -> invoke(offFirst ? "deduct" : "off"));
            await(secondAtLock);
            assertNotEquals(firstSession.get(), secondSession.get());
            awaitDatabaseBlock(secondSession.get(), firstSession.get());
            assertFalse(second.isDone());
            releaseFirst.countDown();
            assertEquals(rollback ? 500 : 0, first.get(5, TimeUnit.SECONDS));
            assertEquals(offFirst && !rollback ? 403 : 0, second.get(5, TimeUnit.SECONDS));
            assertEquals(offFirst && rollback ? "ON" : "OFF", mainRow().get("status"));
            assertEquals(offFirst ? (rollback ? 2 : 3) : (rollback ? 3 : 2),
                    skuRow(target.getId()).get("stock"));
            assertEquals(1, IDENTITY_CALLS.get(), "只有卖家下架请求用户服务，买家扣减不查身份");
        } finally {
            releaseFirst.countDown();
            stopWorkers(workers);
        }
    }

    private static Stream<Arguments> orderedOperations() {
        return Stream.of(true, false).flatMap(offFirst -> Stream.of(true, false)
                .map(rollback -> Arguments.of(offFirst, rollback)));
    }

    /** 真实应用调用返回业务码供Future收集；任何非业务异常都会令Future.get直接失败。 */
    private int invoke(String action) {
        try {
            if (action.equals("off")) {
                UserContext.set(SELLER);
                MockHttpServletRequest request = new MockHttpServletRequest();
                request.addHeader("Authorization", sellerAuthorization);
                RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
                cmd.offShelf(product.getId());
            } else {
                UserContext.set(BUYER);
                assertTrue(cmd.deductStock(target.getId(), request(1)));
            }
            assertFalse(TransactionSynchronizationManager.isActualTransactionActive());
            return 0;
        } catch (BizException exception) {
            assertFalse(TransactionSynchronizationManager.isActualTransactionActive());
            return exception.getCode();
        } finally {
            clearContexts();
        }
    }

    private void awaitDatabaseBlock(int waiting, int blocking) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (System.nanoTime() < deadline) {
            Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM INFORMATION_SCHEMA.SESSIONS "
                    + "WHERE SESSION_ID=? AND BLOCKER_ID=?", Integer.class, waiting, blocking);
            if (count != null && count == 1) {
                return;
            }
            Thread.sleep(10);
        }
        fail("未观察到第二事务等待所属商品行锁");
    }

    private void await(CountDownLatch latch) {
        try {
            assertTrue(latch.await(10, TimeUnit.SECONDS), "测试同步超时");
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new AssertionError(exception);
        }
    }

    private void stopWorkers(ExecutorService workers) throws InterruptedException {
        workers.shutdown();
        if (!workers.awaitTermination(20, TimeUnit.SECONDS)) {
            workers.shutdownNow();
            assertTrue(workers.awaitTermination(5, TimeUnit.SECONDS));
        }
    }

    private Sku saveSku(int stock) {
        Sku sku = ProductDomainService.createSku("红 / L", 0L, stock, 1);
        sku.setProductId(product.getId());
        return skus.save(sku);
    }

    private StockDeductRequest request(Integer quantity) {
        StockDeductRequest request = new StockDeductRequest();
        request.setQuantity(quantity);
        return request;
    }

    private Map<String, Object> mainRow() {
        return jdbc.queryForMap("SELECT * FROM product WHERE id=?", product.getId());
    }

    private Map<String, Object> skuRow(Long id) {
        return jdbc.queryForMap("SELECT * FROM sku WHERE id=?", id);
    }

    private void clearDatabase() {
        jdbc.update("DELETE FROM sku");
        jdbc.update("DELETE FROM product");
        jdbc.update("DELETE FROM attribute_template");
        jdbc.update("DELETE FROM category");
    }

    private void clearContexts() {
        UserContext.clear();
        RequestContextHolder.resetRequestAttributes();
    }

    private void assertCode(ErrorCode code, Runnable action) {
        assertEquals(code.getCode(), assertThrows(BizException.class, action::run).getCode());
    }

    /** 只为真实卖家下架提供可控用户协议响应，库存查询/扣减不应访问此上游。 */
    private static HttpServer startUpstream() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.setExecutor(NETWORK);
            server.createContext("/internal/sellers/current", exchange -> {
                IDENTITY_CALLS.incrementAndGet();
                byte[] body = "{\"code\":0,\"message\":\"success\",\"data\":{\"accountId\":10,\"sellerId\":200}}"
                        .getBytes(StandardCharsets.UTF_8);
                try (exchange) {
                    exchange.getResponseHeaders().set("Content-Type", "application/json");
                    exchange.sendResponseHeaders(200, body.length);
                    exchange.getResponseBody().write(body);
                }
            });
            server.start();
            return server;
        } catch (IOException exception) {
            throw new IllegalStateException("无法启动库存测试的用户协议服务器", exception);
        }
    }
}
