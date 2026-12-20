package com.xingyun.training.product.server;

import com.sun.net.httpserver.HttpServer;
import com.xingyun.training.product.application.ability.UserAbilityProvider;
import com.xingyun.training.product.application.security.UserContext;
import com.xingyun.training.product.common.api.ApiResponse;
import com.xingyun.training.product.common.model.LoginUser;
import com.xingyun.training.product.domain.ability.user.SellerIdentity;
import com.xingyun.training.product.domain.service.TokenService;
import com.xingyun.training.product.infrastructure.port.rpc.user.UserProxyConstants;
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
import org.springframework.boot.test.context.TestComponent;
import org.springframework.cloud.openfeign.FeignClientFactory;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.RequestContextHolder;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * 商品侧认证、能力装配、真实 Feign 网络、故障映射和异常处理的闭环测试。
 * 上游是可控 HTTP 契约服务器，不是真实用户应用，不把此测试冒充双服务/Nacos 联调。
 * 临时入口仅存在于测试源码，不增加任何生产接口或改变 5/12 商品接口进度。
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:user_ability_http_test;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE",
        "spring.cloud.nacos.discovery.enabled=false",
        "app.user-service.connect-timeout-ms=1000",
        "app.user-service.read-timeout-ms=1000"
})
@AutoConfigureMockMvc
@Import(UserAbilityHttpIntegrationTest.TestEndpointConfiguration.class)
class UserAbilityHttpIntegrationTest {

    /** 测试唯一入口，不属于生产 ProductFacade 的业务契约。 */
    private static final String TEST_PATH = "/api/_test/current-seller";
    /** 模拟的正常用户域协议形状，与用户域已实现契约一致。 */
    private static final String SUCCESS = "{\"code\":0,\"message\":\"success\",\"data\":{\"accountId\":10,\"sellerId\":200}}";
    /** 共享服务器只保存本场景的响应计划和请求证据，不打印或提交完整测试 Token。 */
    private static final AtomicReference<Stub> STUB = new AtomicReference<>();
    private static final AtomicReference<String> AUTHORIZATION = new AtomicReference<>();
    private static final AtomicReference<String> REQUEST_TARGET = new AtomicReference<>();
    private static final AtomicInteger REQUEST_COUNT = new AtomicInteger();
    private static final ExecutorService EXECUTOR = Executors.newCachedThreadPool();
    private static final HttpServer UPSTREAM = startUpstream();

    /** 真实商品 HTTP 拦截器与异常处理，只有入站网络由 MockMvc 代替。 */
    @Autowired
    private MockMvc mvc;
    @Autowired
    private TokenService tokens;
    /** 检查 Feign 配置确实作用于唯一目标子上下文，而不是全局 Bean。 */
    @Autowired
    private FeignClientFactory clients;
    @Autowired
    private ApplicationContext applicationContext;

    /** 指向本类独立随机端口，不需要本机 8081、VPN 或 Nacos。 */
    @DynamicPropertySource
    static void configureUpstream(DynamicPropertyRegistry properties) {
        properties.add("app.user-service.url", () -> "http://127.0.0.1:" + UPSTREAM.getAddress().getPort());
    }

    /** 每个场景都重置上游计划和请求上下文，避免认证信息串用。 */
    @BeforeEach
    void setUp() {
        STUB.set(new Stub(200, SUCCESS, 0));
        AUTHORIZATION.set(null);
        REQUEST_TARGET.set(null);
        REQUEST_COUNT.set(0);
        clearContext();
    }

    /** 即使测试失败也清理当前线程的 Web 与登录上下文。 */
    @AfterEach
    void clearContext() {
        UserContext.clear();
        RequestContextHolder.resetRequestAttributes();
    }

    /** 关闭契约服务器及其执行器，不遗留后台服务。 */
    @AfterAll
    static void stopUpstream() {
        UPSTREAM.stop(0);
        EXECUTOR.shutdownNow();
    }

    /** 使用真实商品 Token，经生产拦截器解析后原样透传，不向上游追加任何身份编号参数。 */
    @Test
    void forwardsOriginalTokenAndReturnsIndependentSellerId() throws Exception {
        // Arrange：Token 的 userId 刻意不是卖家编号。
        String token = token(10L, 999L);
        // Act / Assert：使用真实 Feign 请求和本域身份转换。
        mvc.perform(get(TEST_PATH).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.accountId").value(10))
                .andExpect(jsonPath("$.data.sellerId").value(200));
        assertEquals("Bearer " + token, AUTHORIZATION.get());
        assertEquals("GET " + UserProxyConstants.CURRENT_SELLER_PATH, REQUEST_TARGET.get());
        assertEquals(1, REQUEST_COUNT.get());
        assertNull(UserContext.get());
    }

    /** 商品入口缺少认证时应本地拒绝，不为了找身份而调用用户服务。 */
    @Test
    void rejectsMissingTokenWithoutCallingUpstream() throws Exception {
        // Arrange / Act / Assert：仅缺请求头，测试入口本身存在。
        mvc.perform(get(TEST_PATH)).andExpect(status().isUnauthorized());
        assertEquals(0, REQUEST_COUNT.get());
    }

    /** 真实 Feign 返回 401/403 后，本域保持状态和统一消息，不泄露上游正文。 */
    @ParameterizedTest
    @ValueSource(ints = {401, 403})
    void preservesUpstreamIdentityRejections(int status) throws Exception {
        // Arrange：拒绝正文不符合成功结构，不能原样返回。
        STUB.set(new Stub(status, "private-upstream-detail", 0));
        // Act / Assert：本域异常处理负责最终 HTTP 映射。
        mvc.perform(get(TEST_PATH).header("Authorization", "Bearer " + token(10L, 999L)))
                .andExpect(status().is(status))
                .andExpect(jsonPath("$.code").value(status))
                .andExpect(jsonPath("$.data").value(nullValue()));
        assertEquals(1, REQUEST_COUNT.get());
        assertNull(UserContext.get());
    }

    /** 上游 5xx、错误路由或限流均不能伪装成商品参数错误或有效身份。 */
    @ParameterizedTest
    @ValueSource(ints = {400, 404, 429, 500, 503})
    void mapsDependencyHttpFailuresTo503WithoutRetry(int status) throws Exception {
        // Arrange：模拟上游技术或契约故障。
        STUB.set(new Stub(status, "private-upstream-detail", 0));
        // Act / Assert：只有一次真实请求，并以固定本域故障结束。
        assertUnavailable();
        assertEquals(1, REQUEST_COUNT.get());
    }

    /** HTTP 200 但缺失字段、错身份或损坏 JSON，仍然按已确认规则返回 503。 */
    @ParameterizedTest
    @ValueSource(strings = {
            "not-json", "{}", "{\"code\":0,\"data\":null}",
            "{\"code\":0,\"data\":{\"accountId\":11,\"sellerId\":200}}",
            "{\"code\":0,\"data\":{\"accountId\":10,\"sellerId\":200.1}}"
    })
    void mapsInvalidIdentityPayloadTo503(String body) throws Exception {
        // Arrange：不因 HTTP 成功就信任身份数据。
        STUB.set(new Stub(200, body, 0));
        // Act / Assert：真实网络之后仍经过严格协议检查。
        assertUnavailable();
        assertEquals(1, REQUEST_COUNT.get());
    }

    /** 使用短于服务端延迟的测试超时，证明读取超时确实生效且没有自动重试。 */
    @Test
    void mapsReadTimeoutTo503WithoutRetry() throws Exception {
        // Arrange：测试配置读取 1 秒，服务端延迟 2 秒，生产默认仍是 3 秒。
        STUB.set(new Stub(200, SUCCESS, 2000));
        // Act / Assert：由真实 Feign/Socket 等待触发，不 Mock 超时异常。
        assertUnavailable();
        assertEquals(1, REQUEST_COUNT.get());
    }

    /** 不跟随上游重定向，避免把原认证信息送往响应指定的其他地址。 */
    @Test
    void rejectsRedirectWithoutFollowingIt() throws Exception {
        // Arrange：上游返回同服另一路径的重定向，便于统计是否跟随。
        STUB.set(new Stub(302, "redirect", 0));
        // Act / Assert：不追加第二次请求，也不将 Location 当成用户服务新地址。
        assertUnavailable();
        assertEquals(1, REQUEST_COUNT.get());
    }

    /** 连续不同登录账号的请求各自发送原 Token，不缓存之前成功的身份或认证头。 */
    @Test
    void reloadsIdentityAndTokenOnEveryCall() throws Exception {
        // Arrange：先查询第一个账号。
        String first = token(10L, 999L);
        mvc.perform(get(TEST_PATH).header("Authorization", "Bearer " + first)).andExpect(status().isOk());
        // Act：上游与 Token 同时换成另一个账号。
        String second = token(20L, 888L);
        STUB.set(new Stub(200,
                "{\"code\":0,\"data\":{\"accountId\":20,\"sellerId\":300}}", 0));
        // Assert：返回本次身份，不复用旧数据。
        mvc.perform(get(TEST_PATH).header("Authorization", "Bearer " + second))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.sellerId").value(300));
        assertEquals("Bearer " + second, AUTHORIZATION.get());
        assertEquals(2, REQUEST_COUNT.get());
    }

    /** 只有目标 Feign 子上下文拥有认证透传和重试配置，不污染其他客户端或根容器。 */
    @Test
    void scopesFeignConfigurationToUserProxyOnly() {
        // Arrange / Act：查看实际装配，不只验证配置类手动调用结果。
        Request.Options options = clients.getInstance(UserProxyConstants.CONTEXT_ID, Request.Options.class);
        Retryer retryer = clients.getInstance(UserProxyConstants.CONTEXT_ID, Retryer.class);
        // Assert：配置生效且未成为根容器的全局拦截器。
        assertNotNull(options);
        assertEquals(1000, options.readTimeoutMillis());
        assertFalse(options.isFollowRedirects());
        assertSame(Retryer.NEVER_RETRY, retryer);
        assertTrue(applicationContext.getBeansOfType(RequestInterceptor.class).isEmpty());
        assertEquals(1, applicationContext.getBeansOfType(
                com.xingyun.training.product.client.facade.ProductFacade.class).size());
    }

    /** 将本场景故障通过商品侧完整异常处理输出为固定 503。 */
    private void assertUnavailable() throws Exception {
        mvc.perform(get(TEST_PATH).header("Authorization", "Bearer " + token(10L, 999L)))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value(503))
                .andExpect(jsonPath("$.message").value("用户服务暂不可用"))
                .andExpect(jsonPath("$.data").value(nullValue()));
        assertNull(UserContext.get());
    }

    /** 用项目既有 TokenService 签发测试凭证，不改 Token 含义或手工拼接 JWT。 */
    private String token(Long accountId, Long userId) {
        return tokens.issue(new LoginUser(accountId, userId, "SELLER", "测试卖家"));
    }

    /** 本机随机端口的可控契约服务器，覆盖成功、拒绝、协议故障和延迟。 */
    private static HttpServer startUpstream() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.setExecutor(EXECUTOR);
            server.createContext("/", exchange -> {
                Stub plan = STUB.get();
                REQUEST_COUNT.incrementAndGet();
                AUTHORIZATION.set(exchange.getRequestHeaders().getFirst("Authorization"));
                REQUEST_TARGET.set(exchange.getRequestMethod() + " " + exchange.getRequestURI());
                try (exchange) {
                    if (plan.delayMillis() > 0) {
                        Thread.sleep(plan.delayMillis());
                    }
                    if (plan.status() == 302) {
                        exchange.getResponseHeaders().set("Location", "/must-not-follow");
                    }
                    byte[] bytes = plan.body().getBytes(StandardCharsets.UTF_8);
                    exchange.getResponseHeaders().set("Content-Type", "application/json");
                    exchange.sendResponseHeaders(plan.status(), bytes.length);
                    exchange.getResponseBody().write(bytes);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                } catch (IOException ignored) {
                    // 超时测试客户端已断开时，服务端写失败是预期，不打印请求头或正文。
                }
            });
            server.start();
            return server;
        } catch (IOException exception) {
            throw new IllegalStateException("无法启动用户域契约测试服务器", exception);
        }
    }

    /** 测试专用响应计划，不作为生产降级机制。 */
    private record Stub(int status, String body, long delayMillis) {
    }

    /** 临时控制器只通过测试配置注册，生产扫描不会读取 src/test/java。 */
    @TestConfiguration(proxyBeanMethods = false)
    static class TestEndpointConfiguration {
        @Bean
        IdentityTestController identityTestController(UserAbilityProvider abilities) {
            return new IdentityTestController(abilities);
        }
    }

    /** 仅用于验证未来 Cmd 调用方式，不新增生产查询业务。 */
    @RestController
    @TestComponent
    static class IdentityTestController {
        private final UserAbilityProvider abilities;

        IdentityTestController(UserAbilityProvider abilities) {
            this.abilities = abilities;
        }

        /** 从已验证上下文取账号，绝不使用请求自报 sellerId。 */
        @GetMapping(TEST_PATH)
        public ApiResponse<SellerIdentity> current() {
            return ApiResponse.success(abilities.getDefault().currentSeller(UserContext.get().getAccountId()));
        }
    }
}
