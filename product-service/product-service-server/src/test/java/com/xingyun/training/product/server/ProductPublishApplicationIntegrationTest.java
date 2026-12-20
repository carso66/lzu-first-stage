package com.xingyun.training.product.server;

import com.sun.net.httpserver.HttpServer;
import com.xingyun.training.product.application.facade.cmd.ProductCmdFacade;
import com.xingyun.training.product.application.facade.query.ProductQueryFacade;
import com.xingyun.training.product.application.security.UserContext;
import com.xingyun.training.product.client.request.ProductCreateRequest;
import com.xingyun.training.product.client.request.SkuRequest;
import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.domain.dto.SkuDTO;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.common.model.LoginUser;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.aggregate.attribute.repository.AttributeTemplateRepository;
import com.xingyun.training.product.domain.aggregate.category.repository.CategoryRepository;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.repository.ProductRepository;
import com.xingyun.training.product.domain.service.AttributeTemplateDomainService;
import com.xingyun.training.product.domain.service.CategoryDomainService;
import com.xingyun.training.product.domain.service.TokenService;
import com.xingyun.training.product.infrastructure.db.repository.SkuRepositoryImpl;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;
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
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;

/**
 * 真实 Spring Cmd 事务、Feign 网络、H2 和 Query 的应用闭环；测试方法没有 @Transactional。
 * 显式设置可信登录上下文，上游是可控协议服务器，不是入站 HTTP 鉴权或真实用户服务联调。
 *
 * @author 训练项目组
 * @date 2026-12-21
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:w2_product_publish_application_test;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE",
        "spring.cloud.nacos.discovery.enabled=false",
        "spring.cloud.nacos.config.enabled=false"
})
class ProductPublishApplicationIntegrationTest {
    /** 与用户域已实现的精简 current 契约一致，三个身份编号不依赖相等假设。 */
    private static final String SUCCESS = "{\"code\":0,\"message\":\"success\",\"data\":{\"accountId\":10,\"sellerId\":200}}";
    private static final AtomicReference<Reply> REPLY = new AtomicReference<>();
    private static final AtomicInteger CALLS = new AtomicInteger();
    private static final AtomicReference<String> RECEIVED_AUTHORIZATION = new AtomicReference<>();
    private static final AtomicReference<String> RECEIVED_TARGET = new AtomicReference<>();
    private static final ExecutorService EXECUTOR = Executors.newCachedThreadPool();
    private static final HttpServer UPSTREAM = startUpstream();

    /** 真实事务代理，绝不 new Cmd 来假装有事务。 */
    @Autowired
    private ProductCmdFacade cmd;
    @Autowired
    private ProductQueryFacade query;
    @Autowired
    private CategoryRepository categories;
    @Autowired
    private AttributeTemplateRepository templates;
    @Autowired
    private ProductRepository products;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private TokenService tokens;
    /** 只有回滚场景注入异常，默认执行真实规格仓储和数据库操作。 */
    @SpyBean
    private SkuRepositoryImpl skuRepository;
    private Category category;
    private String authorization;

    @DynamicPropertySource
    static void upstreamUrl(DynamicPropertyRegistry properties) {
        properties.add("app.user-service.url", () -> "http://127.0.0.1:" + UPSTREAM.getAddress().getPort());
    }

    /** 只清理本测试专用库，准备数据在 Cmd 事务外提交，不能随失败一起消失。 */
    @BeforeEach
    void setUp() {
        clearContexts();
        clearDatabase();
        REPLY.set(new Reply(200, SUCCESS));
        CALLS.set(0);
        RECEIVED_AUTHORIZATION.set(null);
        RECEIVED_TARGET.set(null);
        Category parent = categories.save(CategoryDomainService.create("服装", null, 0));
        category = categories.save(CategoryDomainService.create("T恤", parent, 0));
        templates.save(AttributeTemplateDomainService.create(parent, "不应继承的父类必填项", null, false, true));
        templates.save(AttributeTemplateDomainService.create(category, "面料", null, false, true));
        LoginUser login = new LoginUser(10L, 999L, "SELLER", "测试卖家");
        UserContext.set(login);
        authorization = "Bearer " + tokens.issue(login);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", authorization);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }

    @AfterEach
    void tearDown() {
        clearContexts();
        clearDatabase();
    }

    @AfterAll
    static void stopUpstream() {
        UPSTREAM.stop(0);
        EXECUTOR.shutdownNow();
    }

    /** 真正提交主表及所有规格，原头透传且保存真实归属；父模板不自动继承。 */
    @Test
    void commitsDraftWithAllSkusAndRealRemoteSellerIdentity() {
        // Arrange
        assertTrue(AopUtils.isAopProxy(cmd));
        assertFalse(TransactionSynchronizationManager.isActualTransactionActive());
        ProductCreateRequest request = request();
        // Act
        ProductResponse created = cmd.create(request);
        // Assert：用例已经结束后重新读真实库，而非只断言返回对象。
        assertFalse(TransactionSynchronizationManager.isActualTransactionActive());
        assertEquals("纯棉T恤", created.getName());
        assertEquals("DRAFT", created.getStatus());
        assertEquals(category.getId(), created.getCategoryId());
        assertEquals(request.getAttributes(), created.getAttributes());
        assertEquals(2, created.getSkus().size());
        assertEquals(1, created.getSkus().get(0).getStatus());
        assertEquals(0, created.getSkus().get(1).getStatus());
        assertEquals(0L, created.getSkus().get(1).getPrice());
        assertEquals(0, created.getSkus().get(1).getStock());
        for (SkuDTO sku : created.getSkus()) {
            assertNotNull(sku.getId());
            assertEquals(created.getId(), sku.getProductId());
        }
        assertEquals(1, productCount());
        assertEquals(2, skuCount());
        assertEquals(200L, jdbc.queryForObject("SELECT seller_id FROM product WHERE id=?", Long.class, created.getId()));
        assertEquals(created, query.detail(created.getId()));
        assertEquals(authorization, RECEIVED_AUTHORIZATION.get());
        assertEquals("GET /internal/sellers/current", RECEIVED_TARGET.get());
        assertEquals(1, CALLS.get());
        assertEquals(" 纯棉T恤 ", request.getName());
        assertNull(request.getSkus().get(0).getStatus());
    }

    /** 第二条真实 INSERT 后抛错；证明此前确实写过，而非“没写入所以看似回滚”。 */
    @Test
    void rollsBackProductAndAllSkusAfterSecondRealInsertFails() {
        // Arrange
        assertTrue(AopUtils.isAopProxy(cmd));
        assertFalse(TransactionSynchronizationManager.isActualTransactionActive());
        AtomicInteger completedWrites = new AtomicInteger();
        AtomicBoolean sawAllRowsInsideTransaction = new AtomicBoolean();
        BizException failure = new BizException(ErrorCode.INTERNAL_ERROR);
        doAnswer(invocation -> {
            assertTrue(TransactionSynchronizationManager.isActualTransactionActive());
            Object saved = invocation.callRealMethod();
            if (completedWrites.incrementAndGet() == 2) {
                sawAllRowsInsideTransaction.set(productCount() == 1 && skuCount() == 2);
                throw failure;
            }
            return saved;
        }).when(skuRepository).save(any(Sku.class));
        // Act
        BizException actual = assertThrows(BizException.class, () -> cmd.create(request()));
        // Assert：退出业务代理后再读，主表和两条规格全部不存在，准备数据仍在。
        assertSame(failure, actual);
        assertEquals(2, completedWrites.get());
        assertTrue(sawAllRowsInsideTransaction.get());
        assertFalse(TransactionSynchronizationManager.isActualTransactionActive());
        assertEquals(0, productCount());
        assertEquals(0, skuCount());
        assertEquals(2, jdbc.queryForObject("SELECT COUNT(*) FROM category", Integer.class));
        assertEquals(2, jdbc.queryForObject("SELECT COUNT(*) FROM attribute_template", Integer.class));
        assertEquals(1, CALLS.get());
    }

    /** 真实 Feign 依赖拒绝/故障/坏身份在任何商品写入前终止，绝不重试放行。 */
    @ParameterizedTest
    @MethodSource("upstreamFailures")
    void rejectsUnreliableSellerBeforeWriting(int status, String body, ErrorCode expected) {
        // Arrange
        REPLY.set(new Reply(status, body));
        // Act
        BizException error = assertThrows(BizException.class, () -> cmd.create(request()));
        // Assert
        assertEquals(expected.getCode(), error.getCode());
        assertEquals(0, productCount());
        assertEquals(0, skuCount());
        assertEquals(1, CALLS.get());
    }

    private static Stream<Arguments> upstreamFailures() {
        return Stream.of(
                Arguments.of(401, "{}", ErrorCode.UNAUTHORIZED),
                Arguments.of(403, "{}", ErrorCode.FORBIDDEN),
                Arguments.of(500, "{}", ErrorCode.USER_SERVICE_UNAVAILABLE),
                Arguments.of(200, "{}", ErrorCode.USER_SERVICE_UNAVAILABLE),
                Arguments.of(200, "{\"code\":0,\"data\":{\"accountId\":20,\"sellerId\":200}}", ErrorCode.USER_SERVICE_UNAVAILABLE),
                Arguments.of(200, "{\"code\":0,\"data\":{\"accountId\":10,\"sellerId\":\"200\"}}", ErrorCode.USER_SERVICE_UNAVAILABLE));
    }

    /** 买家和未登录无需请求用户服务，应用入口自身也不能绕过权限。 */
    @Test
    void rejectsBuyerAndMissingLoginWithoutCallingUpstream() {
        // Arrange
        UserContext.set(new LoginUser(10L, 999L, "BUYER", "买家"));
        // Act / Assert
        assertEquals(ErrorCode.FORBIDDEN.getCode(), assertThrows(BizException.class, () -> cmd.create(request())).getCode());
        UserContext.clear();
        assertEquals(ErrorCode.UNAUTHORIZED.getCode(), assertThrows(BizException.class, () -> cmd.create(request())).getCode());
        assertEquals(0, CALLS.get());
        assertEquals(0, productCount());
        assertEquals(0, skuCount());
    }

    /** 手工伪造一个登录 ThreadLocal 但没有原请求凭据，真实适配仍然拒绝。 */
    @Test
    void rejectsMissingOriginalAuthorizationDespiteSellerContext() {
        // Arrange
        RequestContextHolder.resetRequestAttributes();
        // Act
        BizException error = assertThrows(BizException.class, () -> cmd.create(request()));
        // Assert
        assertEquals(ErrorCode.UNAUTHORIZED.getCode(), error.getCode());
        assertEquals(0, CALLS.get());
        assertEquals(0, productCount());
        assertEquals(0, skuCount());
    }

    /** 真实模板读取后检查必填，不能跳过已存在的必填项而写入草稿。 */
    @Test
    void rejectsMissingDirectRequiredAttributeWithoutPartialWrites() {
        // Arrange
        ProductCreateRequest request = request();
        request.setAttributes(Map.of());
        // Act
        BizException error = assertThrows(BizException.class, () -> cmd.create(request));
        // Assert
        assertEquals(ErrorCode.ATTRIBUTE_REQUIRED.getCode(), error.getCode());
        assertEquals(0, productCount());
        assertEquals(0, skuCount());
    }

    /** 禁用类目或全部禁用规格都不能落库，不在这个批次引入新业务约定。 */
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void rejectsDisabledCategoryOrAllDisabledSkus(boolean disabledCategory) {
        // Arrange
        ProductCreateRequest request = request();
        if (disabledCategory) {
            categories.update(category.getId(), current -> current.setStatus(CommonStatus.DISABLED));
        } else {
            request.getSkus().get(0).setStatus(0);
        }
        // Act
        BizException error = assertThrows(BizException.class, () -> cmd.create(request));
        // Assert
        assertEquals((disabledCategory ? ErrorCode.FORBIDDEN : ErrorCode.PARAM_ERROR).getCode(), error.getCode());
        assertEquals(0, productCount());
        assertEquals(0, skuCount());
    }

    /** 读取不重跑发布校验：草稿/上架/下架、禁用规格都完整可读，且不再远程查人。 */
    @ParameterizedTest
    @EnumSource(ProductStatus.class)
    void detailDoesNotRevalidateSellerCategoryOrTemplates(ProductStatus state) {
        // Arrange：直接仓储状态写入仅作测试准备，不冒充上下架用例已交付。
        ProductResponse created = cmd.create(request());
        products.updateStatus(created.getId(), state);
        categories.update(category.getId(), current -> current.setStatus(CommonStatus.DISABLED));
        templates.save(AttributeTemplateDomainService.create(category, "发布后新增必填", null, false, true));
        REPLY.set(new Reply(503, "{}"));
        UserContext.set(new LoginUser(90L, 90L, "BUYER", "读取者"));
        // Act
        ProductResponse detail = query.detail(created.getId());
        // Assert
        assertEquals(created.getId(), detail.getId());
        assertEquals(state.name(), detail.getStatus());
        assertEquals(created.getAttributes(), detail.getAttributes());
        assertEquals(created.getSkus(), detail.getSkus());
        assertEquals(1, CALLS.get());
    }

    /** 不存在的商品沿用 4101，不去请求用户服务。 */
    @Test
    void rejectsMissingDetailWithoutRemoteCall() {
        // Arrange / Act
        BizException error = assertThrows(BizException.class, () -> query.detail(Long.MAX_VALUE));
        // Assert
        assertEquals(ErrorCode.PRODUCT_NOT_FOUND.getCode(), error.getCode());
        assertEquals(0, CALLS.get());
    }

    private ProductCreateRequest request() {
        ProductCreateRequest request = new ProductCreateRequest();
        request.setName(" 纯棉T恤 ");
        request.setCategoryId(category.getId());
        request.setAttributes(Map.of("面料", "棉", "额外属性", "允许"));
        SkuRequest enabled = new SkuRequest();
        enabled.setSpec("红色/M");
        enabled.setPrice(9900L);
        enabled.setStock(1);
        SkuRequest disabled = new SkuRequest();
        disabled.setPrice(0L);
        disabled.setStock(0);
        disabled.setStatus(0);
        request.setSkus(List.of(enabled, disabled));
        return request;
    }

    private int productCount() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM product", Integer.class);
    }

    private int skuCount() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM sku", Integer.class);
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

    /** 随机本机端口，只承担协议响应；真实能力适配、Spring 事务和数据库都不 Mock。 */
    private static HttpServer startUpstream() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.setExecutor(EXECUTOR);
            server.createContext("/", exchange -> {
                CALLS.incrementAndGet();
                RECEIVED_AUTHORIZATION.set(exchange.getRequestHeaders().getFirst("Authorization"));
                RECEIVED_TARGET.set(exchange.getRequestMethod() + " " + exchange.getRequestURI());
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
            throw new IllegalStateException("无法启动发布应用测试的用户协议服务器", exception);
        }
    }

    /** 只用于本测试，不是生产降级身份。 */
    private record Reply(int status, String body) {
    }
}
