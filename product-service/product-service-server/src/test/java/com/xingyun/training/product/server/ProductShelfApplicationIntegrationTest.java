package com.xingyun.training.product.server;

import com.sun.net.httpserver.HttpServer;
import com.xingyun.training.product.application.facade.cmd.ProductCmdFacade;
import com.xingyun.training.product.application.security.UserContext;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.common.model.LoginUser;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.ability.user.SellerIdentity;
import com.xingyun.training.product.domain.aggregate.attribute.repository.AttributeTemplateRepository;
import com.xingyun.training.product.domain.aggregate.category.repository.CategoryRepository;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import com.xingyun.training.product.domain.service.AttributeTemplateDomainService;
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
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * 真实Spring Cmd事务、有效卖家Feign网络、商品行锁与独立H2的上下架应用闭环。
 * 无外层测试事务；显式设置可信登录/请求上下文，不冒充入站HTTP鉴权或真实用户应用联调。
 *
 * @author 训练项目组
 * @date 2026-12-21
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:w2_product_shelf_application_test;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE;LOCK_TIMEOUT=10000",
        "spring.cloud.nacos.discovery.enabled=false",
        "spring.cloud.nacos.config.enabled=false"
})
@Import(ProductPagePersistenceIntegrationTest.SqlCaptureConfiguration.class)
class ProductShelfApplicationIntegrationTest {
    private static final String SUCCESS = "{\"code\":0,\"message\":\"success\",\"data\":{\"accountId\":10,\"sellerId\":200}}";
    private static final AtomicReference<Reply> REPLY = new AtomicReference<>();
    private static final AtomicInteger CALLS = new AtomicInteger();
    private static final AtomicReference<String> AUTHORIZATION = new AtomicReference<>();
    private static final ExecutorService NETWORK = Executors.newCachedThreadPool();
    private static final HttpServer UPSTREAM = startUpstream();
    private static final LoginUser LOGIN = new LoginUser(10L, 999L, "SELLER", "卖家");
    @Autowired private ProductCmdFacade cmd;
    @Autowired private CategoryRepository categories;
    @Autowired private AttributeTemplateRepository templates;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private TokenService tokens;
    @Autowired private ProductPagePersistenceIntegrationTest.SqlRecorder sql;
    /** 默认全是真实仓储；只在精确故障点注入异常，或在并发测试中暂停真实写入后的事务。 */
    @SpyBean private ProductRepositoryImpl products;
    @SpyBean private SkuRepositoryImpl skus;
    private Category category;
    private Product product;
    private String authorization;

    @DynamicPropertySource
    static void upstreamUrl(DynamicPropertyRegistry registry) {
        registry.add("app.user-service.url", () -> "http://127.0.0.1:" + UPSTREAM.getAddress().getPort());
    }

    /** 先在用例事务外提交夹具，三个身份编号不同，零价零库存与禁用SKU都真实保存。 */
    @BeforeEach
    void setUp() {
        clearContexts();
        clearDatabase();
        CALLS.set(0);
        AUTHORIZATION.set(null);
        REPLY.set(new Reply(200, SUCCESS));
        Category parent = categories.save(CategoryDomainService.create("服装", null, 0));
        category = categories.save(CategoryDomainService.create("T恤", parent, 0));
        templates.save(AttributeTemplateDomainService.create(parent, "父类必填不继承", null, false, true));
        templates.save(AttributeTemplateDomainService.create(category, "面料", List.of("棉"), false, true));
        product = products.save(ProductDomainService.create("商品", category, SellerIdentity.of(10L, 200L),
                Map.of("面料", "棉", "额外属性", "保留"),
                List.of(ProductDomainService.createSku(null, 0L, 0, 1)), List.of()));
        saveSku(0L, 0, 1);
        saveSku(Long.MAX_VALUE, Integer.MAX_VALUE, 0);
        authorization = "Bearer " + tokens.issue(LOGIN);
        installContexts();
        clearInvocations(products, skus);
        sql.clear();
        assertTrue(AopUtils.isAopProxy(cmd));
        assertFalse(TransactionSynchronizationManager.isActualTransactionActive());
    }

    @AfterEach
    void tearDown() {
        sql.stop();
        clearContexts();
        clearDatabase();
    }

    @AfterAll
    static void stopUpstream() {
        UPSTREAM.stop(0);
        NETWORK.shutdownNow();
    }

    /** 真实资格校验先于商品锁，状态提交且无其他商品/SKU字段被覆盖。 */
    @Test
    void commitsOnAndOffWithFreshIdentityBeforeEveryLockAndNoSkuChanges() {
        Map<String, Object> beforeProduct = mainRow();
        List<Map<String, Object>> beforeSkus = skuRows();
        AtomicInteger locks = new AtomicInteger();
        doAnswer(invocation -> {
            assertTrue(TransactionSynchronizationManager.isActualTransactionActive());
            assertFalse(TransactionSynchronizationManager.isCurrentTransactionReadOnly());
            assertEquals(locks.incrementAndGet(), CALLS.get(), "每次应在锁之前重新校验卖家");
            return invocation.callRealMethod();
        }).when(products).findByIdForUpdate(product.getId());

        cmd.onShelf(product.getId());
        assertFalse(TransactionSynchronizationManager.isActualTransactionActive());
        assertEquals("ON", mainRow().get("status"));
        cmd.offShelf(product.getId());
        assertFalse(TransactionSynchronizationManager.isActualTransactionActive());
        assertEquals("OFF", mainRow().get("status"));
        Map<String, Object> after = mainRow();
        after.put("status", beforeProduct.get("status"));
        after.put("updated_at", beforeProduct.get("updated_at"));
        assertEquals(beforeProduct, after);
        assertEquals(beforeSkus, skuRows());
        assertEquals(2, CALLS.get());
        assertEquals(authorization, AUTHORIZATION.get());
        verify(products).updateStatus(product.getId(), ProductStatus.ON);
        verify(products).updateStatus(product.getId(), ProductStatus.OFF);
    }

    /** 合法重复操作不写库，更新时间也不动；每次依旧远程确认，ON复检直接模板与全部SKU。 */
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void repeatedOperationSkipsUpdateButRechecksIdentity(boolean on) {
        jdbc.update("UPDATE product SET status=?,updated_at=1234 WHERE id=?", on ? "ON" : "OFF", product.getId());
        Map<String, Object> before = mainRow();
        sql.clear();
        invoke(on);
        assertEquals(1, CALLS.get());
        verify(products, never()).updateStatus(any(), any());
        assertEquals(before, mainRow());
        assertTrue(sql.selects().stream().anyMatch(statement -> statement.endsWith("for update")));
        if (on) {
            assertTrue(sql.selects().stream().anyMatch(statement -> statement.contains("from sku")));
            assertTrue(sql.selects().stream().anyMatch(statement -> statement.contains("from attribute_template")));
        } else {
            assertTrue(sql.selects().stream().noneMatch(statement -> statement.contains("from sku")
                    || statement.contains("from category") || statement.contains("from attribute_template")));
            verifyNoInteractions(skus);
        }
    }

    /** 已ON也不能跳过上架复检，规则失败所有主从存储字段保持不变。 */
    @ParameterizedTest
    @ValueSource(strings = {"disabled-category", "new-required", "disabled-skus"})
    void invalidRepeatedOnPreservesAllRows(String mode) {
        jdbc.update("UPDATE product SET status='ON' WHERE id=?", product.getId());
        ErrorCode expected = switch (mode) {
            case "disabled-category" -> {
                categories.update(category.getId(), current -> current.setStatus(CommonStatus.DISABLED));
                yield ErrorCode.FORBIDDEN;
            }
            case "new-required" -> {
                templates.save(AttributeTemplateDomainService.create(category, "新增必填", null, false, true));
                yield ErrorCode.ATTRIBUTE_REQUIRED;
            }
            case "disabled-skus" -> {
                jdbc.update("UPDATE sku SET status=0 WHERE product_id=?", product.getId());
                yield ErrorCode.PARAM_ERROR;
            }
            default -> throw new AssertionError(mode);
        };
        Map<String, Object> before = mainRow();
        List<Map<String, Object>> beforeSkus = skuRows();
        assertCode(expected, () -> cmd.onShelf(product.getId()));
        assertEquals(before, mainRow());
        assertEquals(beforeSkus, skuRows());
        verify(products, never()).updateStatus(any(), any());
        assertEquals(1, CALLS.get());
    }

    /** 下架可从草稿开始，类目禁用、缺新必填甚至坏SKU都不妨碍本人停止销售。 */
    @Test
    void offShelfIgnoresBrokenSalePrerequisitesAndNeverLoadsSkus() {
        categories.update(category.getId(), current -> current.setStatus(CommonStatus.DISABLED));
        templates.save(AttributeTemplateDomainService.create(category, "新增必填", null, false, true));
        jdbc.update("UPDATE sku SET status=2 WHERE product_id=?", product.getId());
        List<Map<String, Object>> beforeSkus = skuRows();
        sql.clear();
        cmd.offShelf(product.getId());
        assertEquals("OFF", mainRow().get("status"));
        verifyNoInteractions(skus);
        assertTrue(sql.selects().stream().noneMatch(statement -> statement.contains("from sku")
                || statement.contains("from category") || statement.contains("from attribute_template")));
        assertEquals(beforeSkus, skuRows());
    }

    /** 真实上游401/403、不可用或身份错配均先失败，不获取商品锁、不更新状态。 */
    @ParameterizedTest
    @MethodSource("identityFailures")
    void rejectsIdentityBeforeAnyProductRead(boolean on, int httpStatus, String body, ErrorCode expected) {
        REPLY.set(new Reply(httpStatus, body));
        Map<String, Object> before = mainRow();
        sql.clear();
        assertCode(expected, () -> invoke(on));
        assertEquals(1, CALLS.get());
        verifyNoInteractions(products, skus);
        assertTrue(sql.selects().isEmpty());
        assertEquals(before, mainRow());
    }

    /** 曾经验证成功也不能缓存资格：卖家被禁用后，重复上架及本人下架都拒绝。 */
    @Test
    void revalidatesSellerAfterEarlierSuccessfulOnAndRejectsOffWhenDisabled() {
        cmd.onShelf(product.getId());
        Map<String, Object> before = mainRow();
        clearInvocations(products, skus);
        REPLY.set(new Reply(403, "{}"));
        assertCode(ErrorCode.FORBIDDEN, () -> cmd.onShelf(product.getId()));
        assertCode(ErrorCode.FORBIDDEN, () -> cmd.offShelf(product.getId()));
        assertEquals(3, CALLS.get());
        verifyNoInteractions(products, skus);
        assertEquals(before, mainRow());
    }

    private static Stream<Arguments> identityFailures() {
        return Stream.of(true, false).flatMap(on -> Stream.of(
                Arguments.of(on, 401, "{}", ErrorCode.UNAUTHORIZED),
                Arguments.of(on, 403, "{}", ErrorCode.FORBIDDEN),
                Arguments.of(on, 500, "{}", ErrorCode.USER_SERVICE_UNAVAILABLE),
                Arguments.of(on, 200, "{\"code\":0,\"data\":{\"accountId\":999,\"sellerId\":200}}",
                        ErrorCode.USER_SERVICE_UNAVAILABLE)));
    }

    /** 他人商品在锁主表后拒绝，不读SKU/类目/模板、不覆盖任意字段。 */
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void rejectsOtherOwnerWithoutSaleDataOrWrite(boolean on) {
        jdbc.update("UPDATE product SET seller_id=999 WHERE id=?", product.getId());
        Map<String, Object> before = mainRow();
        sql.clear();
        assertCode(ErrorCode.FORBIDDEN, () -> invoke(on));
        assertEquals(1, CALLS.get());
        assertEquals(1, sql.selects().size());
        assertTrue(sql.selects().getFirst().endsWith("for update"));
        verifyNoInteractions(skus);
        verify(products, never()).updateStatus(any(), any());
        assertEquals(before, mainRow());
    }

    /** 已确认卖家但商品不存在返回4101，而不是成功空数据；不访问任何规格。 */
    @Test
    void rejectsMissingProductAfterIdentityCheck() {
        assertCode(ErrorCode.PRODUCT_NOT_FOUND, () -> cmd.onShelf(Long.MAX_VALUE));
        assertCode(ErrorCode.PRODUCT_NOT_FOUND, () -> cmd.offShelf(Long.MAX_VALUE));
        assertEquals(2, CALLS.get());
        verifyNoInteractions(skus);
        verify(products, never()).updateStatus(any(), any());
    }

    /** 真正执行状态UPDATE后才注入故障；退出代理后验证状态/时间回滚，不能只测“未写”。 */
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void rollsBackAfterActualStatusUpdateThrows(boolean on) {
        Map<String, Object> before = mainRow();
        List<Map<String, Object>> beforeSkus = skuRows();
        BizException failure = new BizException(ErrorCode.INTERNAL_ERROR);
        AtomicInteger completedUpdates = new AtomicInteger();
        doAnswer(invocation -> {
            assertTrue(TransactionSynchronizationManager.isActualTransactionActive());
            invocation.callRealMethod();
            completedUpdates.incrementAndGet();
            assertEquals(on ? "ON" : "OFF", mainRow().get("status"));
            throw failure;
        }).when(products).updateStatus(eq(product.getId()), any());
        assertSame(failure, assertThrows(BizException.class, () -> invoke(on)));
        assertEquals(1, completedUpdates.get());
        assertFalse(TransactionSynchronizationManager.isActualTransactionActive());
        assertEquals(before, mainRow());
        assertEquals(beforeSkus, skuRows());
    }

    /**
     * 两个真实Cmd并发同商品：第二个已做完远程校验，但必须等待第一个事务提交。
     * 第二个再上架应基于最新ON跳过UPDATE；第二个下架则提交OFF，锁不是只包住一条SELECT。
     */
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void serializesActualCmdsAndUsesStateAfterFirstCommit(boolean secondOn) throws Exception {
        ExecutorService workers = Executors.newFixedThreadPool(2);
        CountDownLatch firstUpdated = new CountDownLatch(1);
        CountDownLatch releaseFirst = new CountDownLatch(1);
        CountDownLatch secondAtLock = new CountDownLatch(1);
        AtomicInteger firstSession = new AtomicInteger();
        AtomicInteger secondSession = new AtomicInteger();
        AtomicInteger updates = new AtomicInteger();
        AtomicInteger lockCalls = new AtomicInteger();
        doAnswer(invocation -> {
            int session = jdbc.queryForObject("SELECT SESSION_ID()", Integer.class);
            if (lockCalls.incrementAndGet() == 1) {
                firstSession.set(session);
            } else {
                assertEquals(2, CALLS.get());
                secondSession.set(session);
                secondAtLock.countDown();
            }
            return invocation.callRealMethod();
        }).when(products).findByIdForUpdate(product.getId());
        doAnswer(invocation -> {
            invocation.callRealMethod();
            if (updates.incrementAndGet() == 1) {
                firstUpdated.countDown();
                await(releaseFirst);
            }
            return null;
        }).when(products).updateStatus(eq(product.getId()), any());
        try {
            Future<?> firstCmd = workers.submit(() -> inWorkerContext(true));
            await(firstUpdated);
            Future<?> secondCmd = workers.submit(() -> inWorkerContext(secondOn));
            await(secondAtLock);
            assertNotEquals(firstSession.get(), secondSession.get());
            awaitDatabaseBlock(secondSession.get(), firstSession.get());
            assertFalse(secondCmd.isDone());
            releaseFirst.countDown();
            firstCmd.get(5, TimeUnit.SECONDS);
            secondCmd.get(5, TimeUnit.SECONDS);
            assertEquals(secondOn ? 1 : 2, updates.get());
            assertEquals(secondOn ? "ON" : "OFF", mainRow().get("status"));
            assertEquals(2, CALLS.get());
        } finally {
            releaseFirst.countDown();
            workers.shutdown();
            if (!workers.awaitTermination(15, TimeUnit.SECONDS)) {
                workers.shutdownNow();
                assertTrue(workers.awaitTermination(5, TimeUnit.SECONDS));
            }
        }
    }

    /** 应用层集成显式建立可信上下文，不声称这些测试已经运行HTTP拦截器。 */
    private void installContexts() {
        UserContext.set(LOGIN);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", authorization);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }

    private void inWorkerContext(boolean on) {
        installContexts();
        try {
            invoke(on);
        } finally {
            clearContexts();
        }
    }

    private void invoke(boolean on) {
        if (on) {
            cmd.onShelf(product.getId());
        } else {
            cmd.offShelf(product.getId());
        }
    }

    /** 使用真实H2等待关系，不用固定sleep时长推断工作线程是否到达锁语句。 */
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
        fail("未观察到第二个Cmd等待第一个Cmd的商品行锁");
    }

    private void await(CountDownLatch latch) {
        try {
            assertTrue(latch.await(8, TimeUnit.SECONDS), "测试线程同步超时");
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new AssertionError(exception);
        }
    }

    private void saveSku(Long price, Integer stock, Integer status) {
        Sku sku = ProductDomainService.createSku(null, price, stock, status);
        sku.setProductId(product.getId());
        skus.save(sku);
    }

    private Map<String, Object> mainRow() {
        return jdbc.queryForMap("SELECT * FROM product WHERE id=?", product.getId());
    }

    private List<Map<String, Object>> skuRows() {
        return jdbc.queryForList("SELECT * FROM sku WHERE product_id=? ORDER BY id", product.getId());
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

    /** 本机随机端口只承担用户域精简协议响应，不启动用户应用或注册Nacos。 */
    private static HttpServer startUpstream() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.setExecutor(NETWORK);
            server.createContext("/internal/sellers/current", exchange -> {
                CALLS.incrementAndGet();
                AUTHORIZATION.set(exchange.getRequestHeaders().getFirst("Authorization"));
                Reply reply = REPLY.get();
                byte[] body = reply.body().getBytes(StandardCharsets.UTF_8);
                try (exchange) {
                    exchange.getResponseHeaders().set("Content-Type", "application/json");
                    exchange.sendResponseHeaders(reply.status(), body.length);
                    exchange.getResponseBody().write(body);
                }
            });
            server.start();
            return server;
        } catch (IOException exception) {
            throw new IllegalStateException("无法启动上下架测试的用户协议服务器", exception);
        }
    }

    private record Reply(int status, String body) {
    }
}
