package com.xingyun.training.product.server;

import com.sun.net.httpserver.HttpServer;
import com.xingyun.training.product.common.domain.constants.AuthConstants;
import com.xingyun.training.product.domain.ability.user.UserAbility;
import org.junit.jupiter.api.AfterAll;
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
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 使用本地 HTTP 服务验证用户能力调用的完整 Feign 链路。
 * 测试会检查请求是否到达卖家接口、Authorization 是否透传，以及 JSON 响应能否解码为启用状态。
 */
@SpringBootTest(classes = ProductServiceApplication.class)
class UserAbilityFeignIntegrationTest {

    /** 保存本地下游服务收到的 Authorization 请求头，供测试断言。 */
    private static final AtomicReference<String> receivedAuthorization = new AtomicReference<>();

    /** 模拟用户服务的本地 HTTP 服务，使用随机可用端口避免端口冲突。 */
    private static HttpServer downstreamServer;

    @Autowired
    private UserAbility userAbility;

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

    @Test
    void callsSellerEndpointAndForwardsCurrentAuthorizationHeader() {
        // 准备一个带 Authorization 请求头的模拟入站请求，供 Feign 拦截器从当前请求上下文读取。
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(AuthConstants.TOKEN_HEADER, "Bearer integration-demo-token");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        // 调用领域能力实现。调用会经由 Feign 请求本地服务，并将返回的卖家状态转换为布尔值。
        boolean enabled = userAbility.isSellerEnabled(42L);

        // 确认响应解码及业务判断结果为启用，并确认入站 Authorization 已透传到下游请求。
        assertTrue(enabled);
        assertEquals("Bearer integration-demo-token", receivedAuthorization.get());
    }

    private static void startDownstreamServer() {
        try {
            // 端口设为 0，由操作系统分配当前可用端口。
            downstreamServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            downstreamServer.createContext("/api/sellers/account/42", exchange -> {
                // 记录 Feign 发来的认证头，主测试会检查它是否与入站请求一致。
                receivedAuthorization.set(exchange.getRequestHeaders().getFirst(AuthConstants.TOKEN_HEADER));

                // 返回与用户服务响应结构一致的 JSON，Feign 会将其解码后交给业务实现判断。
                byte[] response = "{\"code\":0,\"message\":\"成功\",\"data\":{\"sellerId\":9,\"accountId\":42,\"status\":1}}"
                        .getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
                exchange.sendResponseHeaders(200, response.length);
                // 写入响应体并在结束时关闭流。
                try (var body = exchange.getResponseBody()) {
                    body.write(response);
                }
            });
            downstreamServer.start();
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to start the local downstream test server", exception);
        }
    }
}
