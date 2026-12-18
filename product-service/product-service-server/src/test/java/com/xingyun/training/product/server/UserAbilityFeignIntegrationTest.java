package com.xingyun.training.product.server;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.xingyun.training.product.application.ability.UserAbilityProvider;
import com.xingyun.training.product.common.domain.constants.AuthConstants;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import feign.FeignException;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * <p> @description 使用本地 HTTP 服务验证 Provider 装配、Feign 响应解码和 Authorization 透传。
 *
 * @author : 李松岩
 * @date : 2026-12-16
 **/
@SpringBootTest(classes = ProductServiceApplication.class)
class UserAbilityFeignIntegrationTest {

    /** 保存本地下游服务收到的 Authorization 请求头，供测试断言。 */
    private static final AtomicReference<String> receivedAuthorization = new AtomicReference<>();

    /** 模拟用户服务的本地 HTTP 服务，使用随机可用端口避免端口冲突。 */
    private static HttpServer downstreamServer;

    @Autowired
    private UserAbilityProvider userAbilityProvider;

    /** 清理请求上下文，隔离每次 Feign 调用的认证信息。 */
    @AfterEach
    void clearRequestContext() {
        RequestContextHolder.resetRequestAttributes();
        receivedAuthorization.set(null);
    }

    @DynamicPropertySource
    static void configureFeignTarget(DynamicPropertyRegistry registry) {
        // 在 Spring 创建 Feign 客户端之前启动下游服务，并将用户服务地址指向该服务。
        startDownstreamServer();
        registry.add("app.user-service.url",
                () -> "http://127.0.0.1:" + downstreamServer.getAddress().getPort());
    }

    @AfterAll
    static void stopDownstreamServer() {
        // 清理当前线程中的模拟请求上下文，避免影响后续测试。
        RequestContextHolder.resetRequestAttributes();
        if (downstreamServer != null) {
            // 测试结束后关闭本地 HTTP 服务。
            downstreamServer.stop(0);
        }
    }

    /** 通过 Provider 调用用户服务，解码卖家资料并透传认证头。 */
    @Test
    void callsSellerEndpointAndForwardsCurrentAuthorizationHeader() {
        // Arrange
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(AuthConstants.TOKEN_HEADER, "Bearer integration-demo-token");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        // Act
        boolean enabled = userAbilityProvider.getDefault().isSellerEnabled(42L);

        // Assert
        assertTrue(enabled);
        assertEquals("Bearer integration-demo-token", receivedAuthorization.get());
    }

    /** Feign 收到 HTTP 404 时由能力实现转换为卖家不存在，且无请求上下文时不发送认证头。 */
    @Test
    void returnsFalseForMissingSeller() {
        // Arrange
        var ability = userAbilityProvider.getDefault();

        // Act
        boolean enabled = ability.isSellerEnabled(44L);

        // Assert
        assertFalse(enabled);
        assertNull(receivedAuthorization.get());
    }

    /** 卖家已禁用或返回账号不匹配时返回 false。 */
    @Test
    void returnsFalseForDisabledOrMismatchedSeller() {
        // Arrange
        var ability = userAbilityProvider.getDefault();

        // Act
        boolean disabled = ability.isSellerEnabled(43L);
        boolean mismatched = ability.isSellerEnabled(46L);

        // Assert
        assertFalse(disabled);
        assertFalse(mismatched);
    }

    /** 用户服务返回 HTTP 401 时传播为未登录业务异常。 */
    @Test
    void throwsUnauthorizedWhenUserServiceReturns401() {
        // Arrange
        var ability = userAbilityProvider.getDefault();

        // Act
        BizException exception = assertThrows(BizException.class, () -> ability.isSellerEnabled(47L));

        // Assert
        assertEquals(ProductServiceErrorCode.UNAUTHORIZED, exception.getErrorCode());
    }

    /** 用户服务故障经真实 Feign 调用继续抛出。 */
    @Test
    void propagatesUserServiceFailure() {
        // Arrange
        var ability = userAbilityProvider.getDefault();

        // Act
        FeignException failure = assertThrows(FeignException.class, () -> ability.isSellerEnabled(45L));

        // Assert
        assertEquals(503, failure.status());
    }

    private static void startDownstreamServer() {
        try {
            // 端口设为 0，由操作系统分配当前可用端口。
            downstreamServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            downstreamServer.createContext("/api/sellers/account/42", exchange -> {
                receivedAuthorization.set(exchange.getRequestHeaders().getFirst(AuthConstants.TOKEN_HEADER));
                writeJson(exchange, 200,
                        "{\"code\":0,\"message\":\"成功\",\"data\":{\"sellerId\":9,\"accountId\":42,\"status\":1}}");
            });
            downstreamServer.createContext("/api/sellers/account/43", exchange -> writeJson(exchange, 200,
                    "{\"code\":0,\"message\":\"成功\",\"data\":{\"sellerId\":10,\"accountId\":43,\"status\":0}}"));
            downstreamServer.createContext("/api/sellers/account/44", exchange -> {
                receivedAuthorization.set(exchange.getRequestHeaders().getFirst(AuthConstants.TOKEN_HEADER));
                exchange.sendResponseHeaders(404, -1);
                exchange.close();
            });
            downstreamServer.createContext("/api/sellers/account/45", exchange -> {
                exchange.sendResponseHeaders(503, -1);
                exchange.close();
            });
            downstreamServer.createContext("/api/sellers/account/46", exchange -> writeJson(exchange, 200,
                    "{\"code\":0,\"message\":\"成功\",\"data\":{\"sellerId\":11,\"accountId\":99,\"status\":1}}"));
            downstreamServer.createContext("/api/sellers/account/47", exchange -> writeJson(exchange, 401,
                    "{\"code\":401,\"message\":\"未登录或登录已过期\",\"data\":null}"));
            downstreamServer.start();
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to start the local downstream test server", exception);
        }
    }

    private static void writeJson(HttpExchange exchange, int status, String payload) throws IOException {
        byte[] response = payload.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(status, response.length);
        try (var body = exchange.getResponseBody()) {
            body.write(response);
        }
    }
}
