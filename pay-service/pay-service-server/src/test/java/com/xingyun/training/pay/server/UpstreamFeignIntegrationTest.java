package com.xingyun.training.pay.server;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.xingyun.training.pay.application.ability.ProductAbilityProvider;
import com.xingyun.training.pay.application.ability.UserAbilityProvider;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.domain.aggregate.order.valueobject.BuyerInfo;
import com.xingyun.training.pay.domain.aggregate.order.valueobject.SkuInfo;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * <p> @description 验证已打包 Feign 接口的装配、HTTP 契约、凭证透传和库存写入重试行为。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
@SpringBootTest
class UpstreamFeignIntegrationTest {

    private static final String AUTHORIZATION = "Bearer integration-demo-token";
    private static final Queue<UpstreamRequest> REQUESTS = new ConcurrentLinkedQueue<>();
    private static HttpServer upstream;

    @Autowired
    private UserAbilityProvider userAbilityProvider;
    @Autowired
    private ProductAbilityProvider productAbilityProvider;
    @Autowired
    private ObjectMapper objectMapper;

    @DynamicPropertySource
    static void configureUpstreamUrls(DynamicPropertyRegistry registry) throws IOException {
        upstream = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        upstream.createContext("/", UpstreamFeignIntegrationTest::respond);
        upstream.start();
        registry.add("spring.cloud.openfeign.client.config.buyerFacade.url", UpstreamFeignIntegrationTest::upstreamUrl);
        registry.add("spring.cloud.openfeign.client.config.accountFacade.url", UpstreamFeignIntegrationTest::upstreamUrl);
        registry.add("spring.cloud.openfeign.client.config.productFacade.url", UpstreamFeignIntegrationTest::upstreamUrl);
    }

    @AfterEach
    void clearRequestContext() {
        RequestContextHolder.resetRequestAttributes();
        REQUESTS.clear();
    }

    @AfterAll
    static void stopUpstream() {
        upstream.stop(0);
    }

    @Test
    void callsClientJarContractsAndForwardsAuthorization() throws IOException {
        // Arrange
        bindAuthorization();

        // Act
        BuyerInfo buyer = userAbilityProvider.getDefault().getBuyerInfo(23L, 100L);
        var productAbility = productAbilityProvider.getDefault();
        SkuInfo sku = productAbility.getSkus(List.of(11L)).get(11L);
        productAbility.deductStock(11L, 2);
        productAbility.restoreStock(11L, 2);

        // Assert
        assertEquals(23L, buyer.getBuyerId());
        assertEquals(100L, buyer.getAccountId());
        assertEquals(1, buyer.getAccountStatus());
        assertEquals("交易商品", sku.getProductName());
        assertEquals(2500L, sku.getPrice());
        List<UpstreamRequest> requests = List.copyOf(REQUESTS);
        assertEquals(List.of("/api/buyers/23", "/api/accounts/100", "/internal/skus/11",
                        "/api/products/8", "/internal/skus/11/deduct", "/internal/skus/11/restore"),
                requests.stream().map(UpstreamRequest::path).toList());
        assertEquals(List.of(AUTHORIZATION), requests.stream().map(UpstreamRequest::authorization).distinct().toList());
        for (UpstreamRequest request : requests.subList(4, 6)) {
            assertEquals("POST", request.method());
            assertEquals(2, objectMapper.readTree(request.body()).get("quantity").intValue());
        }
    }

    @Test
    void doesNotRetryStockWritesAfterRetryableHttpResponses() {
        // Arrange
        bindAuthorization();
        var ability = productAbilityProvider.getDefault();

        // Act
        BizException deduct = assertThrows(BizException.class, () -> ability.deductStock(12L, 1));
        BizException restore = assertThrows(BizException.class, () -> ability.restoreStock(12L, 1));

        // Assert
        assertEquals(PayServiceErrorCode.INTERNAL_ERROR, deduct.getErrorCode());
        assertEquals(PayServiceErrorCode.INTERNAL_ERROR, restore.getErrorCode());
        assertEquals(List.of("/internal/skus/12/deduct", "/internal/skus/12/restore"),
                REQUESTS.stream().map(UpstreamRequest::path).toList());
    }

    private void bindAuthorization() {
        MockHttpServletRequest inbound = new MockHttpServletRequest();
        inbound.addHeader(HttpHeaders.AUTHORIZATION, AUTHORIZATION);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(inbound));
    }

    private static String upstreamUrl() {
        return "http://127.0.0.1:" + upstream.getAddress().getPort();
    }

    private static void respond(HttpExchange exchange) throws IOException {
        try (exchange) {
            String path = exchange.getRequestURI().getPath();
            REQUESTS.add(new UpstreamRequest(path, exchange.getRequestMethod(),
                    exchange.getRequestHeaders().getFirst(HttpHeaders.AUTHORIZATION),
                    new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8)));
            if (path.equals("/internal/skus/12/deduct") || path.equals("/internal/skus/12/restore")) {
                exchange.getResponseHeaders().set(HttpHeaders.RETRY_AFTER, "0");
                exchange.sendResponseHeaders(503, -1);
                return;
            }
            String data = switch (path) {
                case "/api/buyers/23" -> "{\"buyerId\":23,\"accountId\":100,\"status\":1}";
                case "/api/accounts/100" -> "{\"accountId\":100,\"status\":1}";
                case "/internal/skus/11" -> "{\"id\":11,\"productId\":8,\"price\":2500,\"stock\":5,\"status\":1}";
                case "/api/products/8" -> "{\"id\":8,\"name\":\"交易商品\",\"status\":\"ON\"}";
                case "/internal/skus/11/deduct", "/internal/skus/11/restore" -> "true";
                default -> null;
            };
            if (data == null) {
                exchange.sendResponseHeaders(404, -1);
                return;
            }
            byte[] body = ("{\"code\":0,\"message\":\"success\",\"data\":" + data + "}")
                    .getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set(HttpHeaders.CONTENT_TYPE, "application/json; charset=utf-8");
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
        }
    }

    /**
     * <p> @description 下游测试服务接收到的请求内容。
     *
     * @author : 李松岩
     * @date : 2026-12-24
     **/
    private record UpstreamRequest(String path, String method, String authorization, String body) {
    }
}
