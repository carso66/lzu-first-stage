package com.xingyun.training.pay.server;

import com.sun.net.httpserver.HttpServer;
import com.xingyun.training.pay.application.ability.ProductAbilityProvider;
import com.xingyun.training.pay.application.ability.UserAbilityProvider;
import com.xingyun.training.pay.application.security.UserContext;
import com.xingyun.training.pay.common.api.ApiResponse;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.model.LoginUser;
import com.xingyun.training.pay.domain.ability.product.ProductAbility;
import com.xingyun.training.pay.domain.ability.user.UserAbility;
import com.xingyun.training.pay.domain.service.TokenService;
import com.xingyun.training.pay.domain.valueobject.BuyerInfo;
import com.xingyun.training.pay.domain.valueobject.ProductInfo;
import com.xingyun.training.pay.domain.valueobject.SkuInfo;
import com.xingyun.training.pay.infrastructure.port.ability.product.ProductAbilityImpl;
import com.xingyun.training.pay.infrastructure.port.ability.user.UserAbilityImpl;
import com.xingyun.training.pay.infrastructure.port.rpc.product.ProductProxyConstants;
import com.xingyun.training.pay.infrastructure.port.rpc.user.UserProxyConstants;
import feign.Request;
import feign.RequestInterceptor;
import feign.Retryer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.cloud.openfeign.FeignClientFactory;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletWebRequest;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 支付域真实 Feign 网络闭合测试：两个随机端口契约服务器分别冒充用户域和商品域。
 * 这里验证适配、透传、传输失败和配置作用域，不等同于真实三服务/Nacos 联调。
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:pay_cross_service_http_test;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE",
        "spring.cloud.nacos.discovery.enabled=false"
})
@AutoConfigureMockMvc
@Import(CrossServiceAbilityHttpIntegrationTest.TestEndpointConfiguration.class)
class CrossServiceAbilityHttpIntegrationTest {

    private static final String CURRENT_BUYER_PATH = "/api/_test/current-buyer";
    private static final String TEST_SKU_PATH = "/api/_test/skus/{skuId}";
    private static final String TEST_DEDUCT_PATH = "/api/_test/skus/{skuId}/deduct";
    private static final String TEST_PRODUCT_PATH = "/api/_test/products/{id}";
    private static final String USER_OK = "{\"code\":0,\"message\":\"success\",\"data\":"
            + "{\"buyerId\":30,\"accountId\":10,\"name\":\"测试买家\",\"status\":1}}";
    private static final String SKU_OK = "{\"code\":0,\"message\":\"success\",\"data\":"
            + "{\"id\":10,\"productId\":20,\"spec\":\"红色\",\"price\":0,\"stock\":0,"
            + "\"status\":1,\"productStatus\":\"DRAFT\",\"sellable\":false,\"ignored\":\"extra\"}}";
    private static final String PRODUCT_OK = "{\"code\":0,\"message\":\"success\",\"data\":"
            + "{\"id\":20,\"name\":\"测试商品\",\"status\":\"ON\",\"skus\":[]}}";
    private static final String DEDUCT_OK = "{\"code\":0,\"message\":\"success\",\"data\":true}";
    private static final ExecutorService EXECUTOR = Executors.newCachedThreadPool();
    private static final StubServer USER_UPSTREAM = new StubServer("user");
    private static final StubServer PRODUCT_UPSTREAM = new StubServer("product");

    @Autowired
    private MockMvc mvc;
    @Autowired
    private TokenService tokens;
    @Autowired
    private UserAbilityProvider userAbilities;
    @Autowired
    private ProductAbilityProvider productAbilities;
    /** 用于验证配置只存在于各自 Feign 子上下文。 */
    @Autowired
    private FeignClientFactory clients;
    @Autowired
    private ApplicationContext applicationContext;

    /** 每个场景指向各自独立的契约服务器，不依赖本机 8081/8082、VPN 或 Nacos。 */
    @DynamicPropertySource
    static void configureUpstream(DynamicPropertyRegistry properties) {
        properties.add("app.user-service.url", USER_UPSTREAM::baseUrl);
        properties.add("app.product-service.url", PRODUCT_UPSTREAM::baseUrl);
    }

    @BeforeEach
    void setUp() {
        USER_UPSTREAM.reset(new Stub(200, USER_OK, 0));
        PRODUCT_UPSTREAM.reset(new Stub(200, SKU_OK, 0));
        USER_UPSTREAM.requests.set(0);
        PRODUCT_UPSTREAM.requests.set(0);
        clearContext();
    }

    @AfterEach
    void clearContext() {
        UserContext.clear();
        RequestContextHolder.resetRequestAttributes();
    }

    @AfterAll
    static void stopUpstreams() {
        USER_UPSTREAM.close();
        PRODUCT_UPSTREAM.close();
        EXECUTOR.shutdownNow();
    }

    /** Spring 实际装配的是唯一真实 Feign 实现；Provider 没有选中 Mock 或伪造身份。 */
    @Test
    void providersSelectTheRealFeignImplementations() {
        assertInstanceOf(UserAbilityImpl.class, userAbilities.getDefault());
        assertInstanceOf(ProductAbilityImpl.class, productAbilities.getDefault());
        assertEquals("feign", userAbilities.getDefault().provider());
        assertEquals("feign", productAbilities.getDefault().provider());
        assertEquals(1, applicationContext.getBeansOfType(UserAbility.class).size());
        assertEquals(1, applicationContext.getBeansOfType(ProductAbility.class).size());
    }

    /** 当前买家无参 GET 使用真实 Feign；原 Token 原样进认证头，响应字段完整进入本域。 */
    @Test
    void forwardsOriginalTokenAndMapsCurrentBuyer() throws Exception {
        String token = token(10L, 999L);

        mvc.perform(get(CURRENT_BUYER_PATH).header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.buyerId").value(30))
                .andExpect(jsonPath("$.data.accountId").value(10))
                .andExpect(jsonPath("$.data.name").value("测试买家"))
                .andExpect(jsonPath("$.data.status").value(1));

        Received received = USER_UPSTREAM.last();
        assertEquals("GET", received.method());
        assertEquals("/internal/buyers/current", received.target());
        assertEquals("Bearer " + token, received.authorization());
        assertEquals(1, USER_UPSTREAM.requests.get());
        assertEquals(0, PRODUCT_UPSTREAM.requests.get());
        assertNull(UserContext.get());
    }

    /** 缺少 token 时由支付域拦截器直接拒绝，不为了找身份访问用户或商品域。 */
    @Test
    void rejectsMissingTokenWithoutCallingEitherUpstream() throws Exception {
        mvc.perform(get(CURRENT_BUYER_PATH))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));

        assertEquals(0, USER_UPSTREAM.requests.get());
        assertEquals(0, PRODUCT_UPSTREAM.requests.get());
    }

    /** 每次请求动态透传当前 Token，不缓存上一次买家或认证头。 */
    @Test
    void reloadsTokenAndBuyerOnEveryCall() throws Exception {
        String first = token(10L, 999L);
        mvc.perform(get(CURRENT_BUYER_PATH).header(HttpHeaders.AUTHORIZATION, "Bearer " + first))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.buyerId").value(30));

        String second = token(20L, 888L);
        USER_UPSTREAM.reset(new Stub(200,
                "{\"code\":0,\"message\":\"success\",\"data\":"
                        + "{\"buyerId\":40,\"accountId\":20,\"name\":\"另一个买家\",\"status\":0}}", 0));
        mvc.perform(get(CURRENT_BUYER_PATH).header(HttpHeaders.AUTHORIZATION, "Bearer " + second))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.buyerId").value(40))
                .andExpect(jsonPath("$.data.accountId").value(20))
                .andExpect(jsonPath("$.data.status").value(0));

        assertEquals("Bearer " + second, USER_UPSTREAM.last().authorization());
        assertEquals(2, USER_UPSTREAM.requests.get());
    }

    /** 真实 Feign 返回 401/403 后，支付侧保留对应拒绝语义，且不泄漏上游私有正文。 */
    @ParameterizedTest
    @ValueSource(ints = {401, 403})
    void preservesUserAuthenticationAndForbiddenRejections(int status) throws Exception {
        String upstreamBody = status == 401 ? "private-upstream-detail"
                : "{\"code\":403,\"message\":\"private-upstream-detail\",\"data\":null}";
        USER_UPSTREAM.reset(new Stub(status, upstreamBody, 0));

        MvcResult result = mvc.perform(get(CURRENT_BUYER_PATH)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(10L, 999L)))
                .andExpect(status().is(status))
                .andExpect(jsonPath("$.code").value(status))
                .andExpect(jsonPath("$.data").value(nullValue()))
                .andReturn();

        assertFalse(result.getResponse().getContentAsString().contains("private-upstream-detail"));
        assertEquals(1, USER_UPSTREAM.requests.get());
        assertNull(UserContext.get());
    }

    /** 200 但买家数据不符合严格契约时必须拒绝，并由真实网络链走到 503 语义。 */
    @Test
    void rejectsUnusableBuyerPayloadOverRealHttp() {
        USER_UPSTREAM.reset(new Stub(200,
                "{\"code\":0,\"data\":{\"buyerId\":30,\"accountId\":10,\"name\":\"测试买家\",\"status\":2}}", 0));
        bindRequest("Bearer " + token(10L, 999L));

        BizException failure = expectError(503, () -> userAbilities.getDefault().currentBuyer());

        assertNull(failure.getCause());
        assertEquals(1, USER_UPSTREAM.requests.get());
    }

    /** 403/404 的状态码必须和响应体业务码一致；失败体不可信时不能猜成无权限。 */
    @Test
    void refusesUnparseableFailureBodyEvenWhenStatusLooksKnown() {
        USER_UPSTREAM.reset(new Stub(404, "private-upstream-detail", 0));
        bindRequest("Bearer " + token(10L, 999L));

        expectError(503, () -> userAbilities.getDefault().currentBuyer());

        assertEquals(1, USER_UPSTREAM.requests.get());
    }

    /** 上游 5xx 映射为依赖失败；最终 BizException 不带 cause、不包含上游隐私内容。 */
    @Test
    void mapsDependencyServerErrorWithoutLeakingDetails() {
        USER_UPSTREAM.reset(new Stub(500,
                "{\"code\":500,\"message\":\"private-upstream-detail\",\"data\":null}", 0));
        bindRequest("Bearer " + token(10L, 999L));

        BizException failure = expectError(503, () -> userAbilities.getDefault().currentBuyer());

        assertNull(failure.getCause());
        assertFalse(failure.getMessage().contains("private-upstream-detail"));
        assertEquals(1, USER_UPSTREAM.requests.get());
    }

    /** 各能力未认可的 HTTP 状态（本用例中的 500、403、429）即使携带已知业务码，也必须统一为依赖故障。 */
    @Test
    void ignoresKnownBusinessCodesOnUnrecognizedHttpStatus() {
        bindRequest("Bearer " + token(10L, 999L));

        USER_UPSTREAM.reset(new Stub(500,
                "{\"code\":2001,\"message\":\"private-upstream-detail\",\"data\":null}", 0));
        expectError(503, () -> userAbilities.getDefault().currentBuyer());
        assertEquals(1, USER_UPSTREAM.requests.get());

        PRODUCT_UPSTREAM.reset(new Stub(500,
                "{\"code\":4202,\"message\":\"private-upstream-detail\",\"data\":null}", 0));
        expectError(503, () -> productAbilities.getDefault().deductStock(10L, 2));

        PRODUCT_UPSTREAM.reset(new Stub(403,
                "{\"code\":4101,\"message\":\"private-upstream-detail\",\"data\":null}", 0));
        expectError(503, () -> productAbilities.getDefault().getProduct(20L));

        PRODUCT_UPSTREAM.reset(new Stub(429,
                "{\"code\":4201,\"message\":\"private-upstream-detail\",\"data\":null}", 0));
        expectError(503, () -> productAbilities.getDefault().getSku(10L));
    }

    /** 上游响应中途断开时按依赖失败处理；买家查询不自动重试。 */
    @Test
    void mapsUserTransportFailureToDependencyFailureWithoutRetry() {
        USER_UPSTREAM.reset(new Stub(200, USER_OK, 0, true));
        bindRequest("Bearer " + token(10L, 999L));

        expectError(503, () -> userAbilities.getDefault().currentBuyer());

        assertEquals(1, USER_UPSTREAM.requests.get());
    }

    /** 有副作用的扣库存遇到传输失败也不能自动重试，否则可能重复扣减。 */
    @Test
    void doesNotRetryDeductWhenProductTransportFails() {
        PRODUCT_UPSTREAM.reset(new Stub(200, DEDUCT_OK, 0, true));
        bindRequest("Bearer " + token(10L, 999L));

        expectError(503, () -> productAbilities.getDefault().deductStock(10L, 2));

        assertEquals(1, PRODUCT_UPSTREAM.requests.get());
    }

    /** 302 不能被自动跟随，认证头不能随 Location 发往第二个地址。 */
    @Test
    void doesNotFollowRedirectFromUserService() {
        USER_UPSTREAM.reset(new Stub(302, "redirect", 0));
        bindRequest("Bearer " + token(10L, 999L));

        expectError(503, () -> userAbilities.getDefault().currentBuyer());

        assertEquals(1, USER_UPSTREAM.requests.get());
        assertEquals("/internal/buyers/current", USER_UPSTREAM.last().target());
    }

    /** 没有入站 Servlet 请求时不能用系统身份代调；两个代理都在发出网络请求前拒绝。 */
    @Test
    void refusesProxyCallsWithoutIncomingServletRequest() {
        expectError(401, () -> userAbilities.getDefault().currentBuyer());
        expectError(401, () -> productAbilities.getDefault().getSku(10L));

        assertEquals(0, USER_UPSTREAM.requests.get());
        assertEquals(0, PRODUCT_UPSTREAM.requests.get());
    }

    /** SKU 使用内部 GET 路径，严格映射七个字段并忽略未消费额外字段。 */
    @Test
    void forwardsProductTokenAndMapsSkuFields() throws Exception {
        String token = token(10L, 999L);

        mvc.perform(get(TEST_SKU_PATH, 10L).header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.skuId").value(10))
                .andExpect(jsonPath("$.data.productId").value(20))
                .andExpect(jsonPath("$.data.spec").value("红色"))
                .andExpect(jsonPath("$.data.price").value(0))
                .andExpect(jsonPath("$.data.stock").value(0))
                .andExpect(jsonPath("$.data.status").value(1))
                .andExpect(jsonPath("$.data.productStatus").value("DRAFT"))
                .andExpect(jsonPath("$.data.sellable").value(false));

        Received received = PRODUCT_UPSTREAM.last();
        assertEquals("GET", received.method());
        assertEquals("/internal/skus/10", received.target());
        assertEquals("Bearer " + token, received.authorization());
        assertEquals(1, PRODUCT_UPSTREAM.requests.get());
        assertEquals(0, USER_UPSTREAM.requests.get());
    }

    /** 商品详情走 `/api/products/{id}`，支付模型只取商品编号和名称。 */
    @Test
    void mapsOnlyProductIdentityAndNameFromDetailEndpoint() throws Exception {
        PRODUCT_UPSTREAM.reset(new Stub(200, PRODUCT_OK, 0));
        String token = token(10L, 999L);

        mvc.perform(get(TEST_PRODUCT_PATH, 20L).header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.productId").value(20))
                .andExpect(jsonPath("$.data.name").value("测试商品"))
                .andExpect(jsonPath("$.data.skus").doesNotExist());

        Received received = PRODUCT_UPSTREAM.last();
        assertEquals("GET", received.method());
        assertEquals("/api/products/20", received.target());
        assertEquals("Bearer " + token, received.authorization());
        assertEquals(1, PRODUCT_UPSTREAM.requests.get());
    }

    /** 扣库存只发一次 POST，正文精确为 `{"quantity":2}`，绝不附带其他字段。 */
    @Test
    void deductsStockOnceWithExactPostBody() throws Exception {
        PRODUCT_UPSTREAM.reset(new Stub(200, DEDUCT_OK, 0));
        String token = token(10L, 999L);

        mvc.perform(post(TEST_DEDUCT_PATH, 10L).param("quantity", "2")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data").value(true));

        Received received = PRODUCT_UPSTREAM.last();
        assertEquals("POST", received.method());
        assertEquals("/internal/skus/10/deduct", received.target());
        assertEquals("Bearer " + token, received.authorization());
        assertEquals("{\"quantity\":2}", received.body());
        assertTrue(received.contentType() != null && received.contentType().startsWith("application/json"));
        assertEquals(1, PRODUCT_UPSTREAM.requests.get());
    }

    /** 真实 Feign 的已知失败按契约映射；未知 403、data=false 都不能伪装成成功或参数错误。 */
    @Test
    void mapsKnownProductFailuresOverRealHttp() {
        bindRequest("Bearer " + token(10L, 999L));

        PRODUCT_UPSTREAM.reset(new Stub(409,
                "{\"code\":4202,\"message\":\"private-upstream-detail\",\"data\":null}", 0));
        expectError(5102, () -> productAbilities.getDefault().deductStock(10L, 2));
        assertEquals("POST", PRODUCT_UPSTREAM.last().method());
        assertEquals("/internal/skus/10/deduct", PRODUCT_UPSTREAM.last().target());

        PRODUCT_UPSTREAM.reset(new Stub(404,
                "{\"code\":4201,\"message\":\"private-upstream-detail\",\"data\":null}", 0));
        expectError(400, () -> productAbilities.getDefault().getSku(10L));

        PRODUCT_UPSTREAM.reset(new Stub(404,
                "{\"code\":4101,\"message\":\"private-upstream-detail\",\"data\":null}", 0));
        expectError(400, () -> productAbilities.getDefault().getProduct(20L));

        PRODUCT_UPSTREAM.reset(new Stub(403,
                "{\"code\":403,\"message\":\"private-upstream-detail\",\"data\":null}", 0));
        expectError(503, () -> productAbilities.getDefault().getProduct(20L));

        PRODUCT_UPSTREAM.reset(new Stub(200, "{\"code\":0,\"message\":\"success\",\"data\":false}", 0));
        expectError(503, () -> productAbilities.getDefault().deductStock(10L, 2));
    }

    /** 两个窄代理沿用 Feign 默认超时、禁重定向、禁重试，且配置只作用于各自 Feign 子上下文。 */
    @Test
    void scopesFeignConfigurationToEachProxyOnly() {
        Request.Options userOptions = clients.getInstance(UserProxyConstants.CONTEXT_ID, Request.Options.class);
        Request.Options productOptions = clients.getInstance(ProductProxyConstants.CONTEXT_ID, Request.Options.class);
        Retryer userRetryer = clients.getInstance(UserProxyConstants.CONTEXT_ID, Retryer.class);
        Retryer productRetryer = clients.getInstance(ProductProxyConstants.CONTEXT_ID, Retryer.class);

        assertEquals(10000, userOptions.connectTimeoutMillis());
        assertEquals(60000, userOptions.readTimeoutMillis());
        assertEquals(10000, productOptions.connectTimeoutMillis());
        assertEquals(60000, productOptions.readTimeoutMillis());
        assertFalse(userOptions.isFollowRedirects());
        assertFalse(productOptions.isFollowRedirects());
        assertSame(Retryer.NEVER_RETRY, userRetryer);
        assertSame(Retryer.NEVER_RETRY, productRetryer);
        assertTrue(applicationContext.getBeansOfType(RequestInterceptor.class).isEmpty());
    }

    /** 签发项目真实 JWT，令牌中的 userId 刻意不是买家编号，防止把登录编号当 buyerId。 */
    private String token(Long accountId, Long userId) {
        return tokens.issue(new LoginUser(accountId, userId, "BUYER", "测试买家"));
    }

    /** 直接用 Ability 验证 503 映射时为读取原 Authorization 提供一个真实的入站请求属性。 */
    private void bindRequest(String authorization) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(HttpHeaders.AUTHORIZATION, authorization);
        RequestContextHolder.setRequestAttributes(new ServletWebRequest(request));
    }

    private BizException expectError(int code, Runnable action) {
        BizException failure = assertThrows(BizException.class, action::run);
        assertEquals(code, failure.getCode());
        return failure;
    }

    /** 仅测试源码注册的调用入口，不是生产业务接口，也不属于第11步的 Controller 交付。 */
    @TestConfiguration(proxyBeanMethods = false)
    static class TestEndpointConfiguration {
        @Bean
        AbilityTestController abilityTestController(UserAbilityProvider users,
                                                     ProductAbilityProvider products) {
            return new AbilityTestController(users, products);
        }
    }

    /** 测试控制器把调用结果交回本域统一响应处理，便于验证真实的 HTTP 往返。 */
    @RestController
    static class AbilityTestController {
        private final UserAbilityProvider users;
        private final ProductAbilityProvider products;

        AbilityTestController(UserAbilityProvider users, ProductAbilityProvider products) {
            this.users = users;
            this.products = products;
        }

        @GetMapping(CURRENT_BUYER_PATH)
        public ApiResponse<BuyerInfo> currentBuyer() {
            return ApiResponse.success(users.getDefault().currentBuyer());
        }

        @GetMapping(TEST_SKU_PATH)
        public ApiResponse<SkuInfo> sku(@PathVariable Long skuId) {
            return ApiResponse.success(products.getDefault().getSku(skuId));
        }

        @GetMapping(TEST_PRODUCT_PATH)
        public ApiResponse<ProductInfo> product(@PathVariable Long id) {
            return ApiResponse.success(products.getDefault().getProduct(id));
        }

        @PostMapping(TEST_DEDUCT_PATH)
        public ApiResponse<Boolean> deduct(@PathVariable Long skuId, @RequestParam int quantity) {
            return ApiResponse.success(products.getDefault().deductStock(skuId, quantity));
        }
    }

    /** 每个上游独立持有的响应计划与请求证据，避免两个服务的桩互相串数据。 */
    private static final class StubServer {
        private final HttpServer server;
        private final AtomicReference<Stub> plan = new AtomicReference<>();
        private final AtomicReference<Received> received = new AtomicReference<>();
        private final AtomicInteger requests = new AtomicInteger();

        private StubServer(String name) {
            try {
                server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            } catch (IOException exception) {
                throw new IllegalStateException("无法启动" + name + "域契约测试服务器", exception);
            }
            server.setExecutor(EXECUTOR);
            server.createContext("/", exchange -> {
                Stub current = plan.get();
                requests.incrementAndGet();
                String requestBody = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                received.set(new Received(
                        exchange.getRequestMethod(),
                        exchange.getRequestURI().toString(),
                        exchange.getRequestHeaders().getFirst("Authorization"),
                        requestBody,
                        exchange.getRequestHeaders().getFirst("Content-Type")));
                try (exchange) {
                    if (current.delayMillis() > 0) {
                        Thread.sleep(current.delayMillis());
                    }
                    if (current.truncateResponse()) {
                        // 已声明正常响应长度，却只写一小段就关闭连接，模拟传输中途失败。
                        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
                        exchange.sendResponseHeaders(current.status(), 64);
                        exchange.getResponseBody().write("{\"code\":0".getBytes(StandardCharsets.UTF_8));
                        exchange.getResponseBody().flush();
                        return;
                    }
                    if (current.status() == 302) {
                        exchange.getResponseHeaders().set("Location", "/must-not-follow");
                    }
                    byte[] bytes = current.body().getBytes(StandardCharsets.UTF_8);
                    exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
                    exchange.sendResponseHeaders(current.status(), bytes.length);
                    exchange.getResponseBody().write(bytes);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                } catch (IOException ignored) {
                    // 超时场景客户端会先断开，此处写失败是预期，不输出请求头或正文。
                }
            });
            server.start();
        }

        private void reset(Stub stub) {
            plan.set(stub);
            received.set(null);
        }

        private String baseUrl() {
            return "http://127.0.0.1:" + server.getAddress().getPort();
        }

        private Received last() {
            return received.get();
        }

        private void close() {
            server.stop(0);
        }
    }

    /** 可控的 HTTP 响应计划，只用于测试。truncateResponse=true 表示故意截断响应体。 */
    private record Stub(int status, String body, long delayMillis, boolean truncateResponse) {
        private Stub(int status, String body, long delayMillis) {
            this(status, body, delayMillis, false);
        }
    }

    /** 一次上游收到的请求证据，不包含完整 Token 之外的隐私信息。 */
    private record Received(String method, String target, String authorization,
                            String body, String contentType) {
    }
}
