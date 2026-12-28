package com.xingyun.training.pay.server;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.xingyun.training.pay.application.ability.ProductAbilityProvider;
import com.xingyun.training.pay.application.ability.TokenAbilityProvider;
import com.xingyun.training.pay.application.ability.UserAbilityProvider;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.domain.aggregate.account.valueobject.UserContext;
import com.xingyun.training.pay.domain.aggregate.order.valueobject.BuyerInfo;
import com.xingyun.training.pay.domain.aggregate.order.valueobject.SkuInfo;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.ResultMatcher;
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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * <p> @description 验证已打包 Feign 接口的装配、HTTP 契约、凭证透传和库存写入重试行为。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:trade_http;MODE=MySQL;DATABASE_TO_LOWER=TRUE",
        "app.payment.mock-callback-enabled=true"
})
@AutoConfigureMockMvc
class UpstreamFeignIntegrationTest {

    private static final String AUTHORIZATION = "Bearer integration-demo-token";
    private static final Queue<UpstreamRequest> REQUESTS = new ConcurrentLinkedQueue<>();
    private static HttpServer upstream;
    private static volatile boolean productChanged;

    @Autowired
    private UserAbilityProvider userAbilityProvider;
    @Autowired
    private ProductAbilityProvider productAbilityProvider;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private TokenAbilityProvider tokenAbilityProvider;
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JdbcTemplate jdbc;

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
        productChanged = false;
        jdbc.update("DELETE FROM payment");
        jdbc.update("DELETE FROM order_item");
        jdbc.update("DELETE FROM orders");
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
        productAbility.deductStock(11L, 2, "ORD-TEST_11");
        productAbility.restoreStock(11L, 2, "ORD-TEST_11");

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
            assertEquals("ORD-TEST_11", objectMapper.readTree(request.body()).get("deductRequestId").asText());
        }
    }

    @Test
    void doesNotRetryStockWritesAfterRetryableHttpResponses() {
        // Arrange
        bindAuthorization();
        var ability = productAbilityProvider.getDefault();

        // Act
        BizException deduct = assertThrows(BizException.class, () -> ability.deductStock(12L, 1, "ORD-TEST_11"));
        BizException restore = assertThrows(BizException.class, () -> ability.restoreStock(12L, 1, "ORD-TEST_11"));

        // Assert
        assertEquals(PayServiceErrorCode.INTERNAL_ERROR, deduct.getErrorCode());
        assertEquals(PayServiceErrorCode.INTERNAL_ERROR, restore.getErrorCode());
        assertEquals(List.of("/internal/skus/12/deduct", "/internal/skus/12/restore"),
                REQUESTS.stream().map(UpstreamRequest::path).toList());
    }

    @Test
    void purchasesAtServerPriceAndCompletesPaymentThroughHttp() throws Exception {
        // Arrange
        String authorization = buyerAuthorization(100L, 23L);

        // Act
        ResultActions created = mockMvc.perform(post("/api/orders")
                .header(HttpHeaders.AUTHORIZATION, authorization)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"items":[{"skuId":11,"quantity":1},{"skuId":13,"quantity":2}],"amount":1}
                        """));
        String orderNo = responseNumber(created, "orderNo");
        List<UpstreamRequest> creationRequests = List.copyOf(REQUESTS);
        REQUESTS.clear();
        productChanged = true;
        ResultActions detail = mockMvc.perform(get("/api/orders/{orderNo}", orderNo)
                .header(HttpHeaders.AUTHORIZATION, authorization));
        ResultActions initiated = startPayment(authorization, orderNo);
        String paymentNo = responseNumber(initiated, "paymentNo");
        ResultActions repeatedInitiation = startPayment(authorization, orderNo);
        ResultActions callback = mockMvc.perform(post("/api/payments/{paymentNo}/mock-success", paymentNo));
        var paidRow = jdbc.queryForMap("SELECT status, updated_at, version FROM orders WHERE order_no = ?", orderNo);
        var paymentRow = jdbc.queryForMap("SELECT status, updated_at, version FROM payment WHERE payment_no = ?", paymentNo);
        ResultActions repeatedCallback = mockMvc.perform(post("/api/payments/{paymentNo}/mock-success", paymentNo));
        ResultActions payment = mockMvc.perform(get("/api/payments/{paymentNo}", paymentNo)
                .header(HttpHeaders.AUTHORIZATION, authorization));
        ResultActions page = mockMvc.perform(get("/api/orders/page").param("status", "PAID")
                .header(HttpHeaders.AUTHORIZATION, authorization));
        ResultActions emptyPage = mockMvc.perform(get("/api/orders/page").param("page", "2").param("size", "1")
                .header(HttpHeaders.AUTHORIZATION, authorization));

        // Assert
        created.andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.message").value("success"))
                .andExpect(jsonPath("$.data.status").value("CREATED"))
                .andExpect(jsonPath("$.data.buyerId").value(23))
                .andExpect(jsonPath("$.data.amount").value(4500))
                .andExpect(jsonPath("$.data.createdAt").isNumber())
                .andExpect(jsonPath("$.data.items.length()").value(2))
                .andExpect(jsonPath("$.data.items[0].skuId").value(11))
                .andExpect(jsonPath("$.data.items[0].amount").value(2500))
                .andExpect(jsonPath("$.data.items[1].quantity").value(2))
                .andExpect(jsonPath("$.data.items[1].amount").value(2000));
        List<UpstreamRequest> deductions = creationRequests.stream().filter(r -> r.path().endsWith("/deduct")).toList();
        assertEquals(List.of("/internal/skus/11/deduct", "/internal/skus/13/deduct"),
                deductions.stream().map(UpstreamRequest::path).toList());
        assertEquals(List.of(authorization),
                creationRequests.stream().map(UpstreamRequest::authorization).distinct().toList());
        detail.andExpect(status().isOk())
                .andExpect(jsonPath("$.data.orderNo").value(orderNo))
                .andExpect(jsonPath("$.data.amount").value(4500))
                .andExpect(jsonPath("$.data.items[0].productName").value("交易商品"))
                .andExpect(jsonPath("$.data.items[0].price").value(2500));
        assertPayment(initiated, paymentNo, orderNo, "INIT", 4500);
        assertPayment(repeatedInitiation, paymentNo, orderNo, "INIT", 4500);
        assertPayment(callback, paymentNo, orderNo, "SUCCESS", 4500);
        assertPayment(repeatedCallback, paymentNo, orderNo, "SUCCESS", 4500);
        assertPayment(payment, paymentNo, orderNo, "SUCCESS", 4500);
        page.andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.page").value(1)).andExpect(jsonPath("$.data.size").value(10))
                .andExpect(jsonPath("$.data.list[0].orderNo").value(orderNo))
                .andExpect(jsonPath("$.data.list[0].status").value("PAID"))
                .andExpect(jsonPath("$.data.list[0].items[0].price").value(2500));
        emptyPage.andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.page").value(2)).andExpect(jsonPath("$.data.size").value(1))
                .andExpect(jsonPath("$.data.list").isEmpty());
        assertEquals(100L, jdbc.queryForObject("SELECT account_id FROM orders WHERE order_no = ?", Long.class, orderNo));
        assertEquals(2L, jdbc.queryForObject("SELECT COUNT(*) FROM order_item WHERE order_no = ?", Long.class, orderNo));
        assertEquals(1L, jdbc.queryForObject("SELECT COUNT(*) FROM payment WHERE order_no = ?", Long.class, orderNo));
        assertEquals("PAID", paidRow.get("status"));
        assertEquals("SUCCESS", paymentRow.get("status"));
        assertEquals(paidRow, jdbc.queryForMap("SELECT status, updated_at, version FROM orders WHERE order_no = ?", orderNo));
        assertEquals(paymentRow,
                jdbc.queryForMap("SELECT status, updated_at, version FROM payment WHERE payment_no = ?", paymentNo));
        assertTrue(REQUESTS.isEmpty());
    }

    @Test
    void enforcesOwnershipAndRestoresStockWhenCancelling() throws Exception {
        // Arrange
        String authorization = buyerAuthorization(100L, 23L);
        String otherBuyer = buyerAuthorization(200L, 24L);
        String orderNo = responseNumber(mockMvc.perform(post("/api/orders")
                .header(HttpHeaders.AUTHORIZATION, authorization)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"items":[{"skuId":11,"quantity":1},{"skuId":11,"quantity":1}]}
                        """)), "orderNo");
        assertEquals(1L, jdbc.queryForObject("SELECT COUNT(*) FROM order_item WHERE order_no = ?", Long.class, orderNo));
        List<UpstreamRequest> deductions = REQUESTS.stream().filter(r -> r.path().endsWith("/deduct")).toList();
        assertEquals(1, deductions.size());
        assertEquals(2, objectMapper.readTree(deductions.getFirst().body()).get("quantity").intValue());
        assertEquals(orderNo + "_11", objectMapper.readTree(deductions.getFirst().body()).get("deductRequestId").asText());
        String paymentNo = responseNumber(startPayment(authorization, orderNo), "paymentNo");
        REQUESTS.clear();

        // Act
        ResultActions foreignOrder = mockMvc.perform(get("/api/orders/{orderNo}", orderNo)
                .header(HttpHeaders.AUTHORIZATION, otherBuyer));
        ResultActions foreignPayment = mockMvc.perform(get("/api/payments/{paymentNo}", paymentNo)
                .header(HttpHeaders.AUTHORIZATION, otherBuyer));
        ResultActions foreignCancel = mockMvc.perform(post("/api/orders/{orderNo}/cancel", orderNo)
                .header(HttpHeaders.AUTHORIZATION, otherBuyer));
        ResultActions foreignInitiation = startPayment(otherBuyer, orderNo);
        ResultActions foreignPage = mockMvc.perform(get("/api/orders/page")
                .header(HttpHeaders.AUTHORIZATION, otherBuyer));
        String statusBeforeCancel = jdbc.queryForObject("SELECT status FROM orders WHERE order_no = ?", String.class, orderNo);
        ResultActions cancel = mockMvc.perform(post("/api/orders/{orderNo}/cancel", orderNo)
                .header(HttpHeaders.AUTHORIZATION, authorization));
        ResultActions repeatedCancel = mockMvc.perform(post("/api/orders/{orderNo}/cancel", orderNo)
                .header(HttpHeaders.AUTHORIZATION, authorization));
        ResultActions failedCallback = mockMvc.perform(post("/api/payments/{paymentNo}/mock-success", paymentNo));
        ResultActions payment = mockMvc.perform(get("/api/payments/{paymentNo}", paymentNo)
                .header(HttpHeaders.AUTHORIZATION, authorization));

        // Assert
        assertError(foreignOrder, status().isNotFound(), PayServiceErrorCode.ORDER_NOT_FOUND);
        assertError(foreignPayment, status().isNotFound(), PayServiceErrorCode.PAYMENT_NOT_FOUND);
        assertError(foreignCancel, status().isNotFound(), PayServiceErrorCode.ORDER_NOT_FOUND);
        assertError(foreignInitiation, status().isNotFound(), PayServiceErrorCode.ORDER_NOT_FOUND);
        foreignPage.andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(0))
                .andExpect(jsonPath("$.data.list").isEmpty());
        assertEquals("CREATED", statusBeforeCancel);
        cancel.andExpect(status().isOk()).andExpect(content().json("""
                {"code":0,"message":"success","data":null}
                """, true));
        assertError(repeatedCancel, status().isConflict(), PayServiceErrorCode.INVALID_STATUS);
        assertError(failedCallback, status().isConflict(), PayServiceErrorCode.INVALID_STATUS);
        assertPayment(payment, paymentNo, orderNo, "FAILED", 5000);
        assertEquals("CANCELLED", jdbc.queryForObject("SELECT status FROM orders WHERE order_no = ?", String.class, orderNo));
        assertEquals("SUCCESS",
                jdbc.queryForObject("SELECT stock_restore_status FROM orders WHERE order_no = ?", String.class, orderNo));
        assertEquals("FAILED",
                jdbc.queryForObject("SELECT status FROM payment WHERE payment_no = ?", String.class, paymentNo));
        List<UpstreamRequest> restores = List.copyOf(REQUESTS);
        assertEquals(List.of("/internal/skus/11/restore"), restores.stream().map(UpstreamRequest::path).toList());
        assertEquals("POST", restores.getFirst().method());
        assertEquals(authorization, restores.getFirst().authorization());
        assertEquals(2, objectMapper.readTree(restores.getFirst().body()).get("quantity").intValue());
        assertEquals(orderNo + "_11", objectMapper.readTree(restores.getFirst().body()).get("deductRequestId").asText());
    }

    private String buyerAuthorization(long accountId, long buyerId) {
        String token = tokenAbilityProvider.getDefault().issue(new UserContext(accountId, buyerId, "BUYER", "交易买家"));
        return "Bearer " + token;
    }

    private ResultActions startPayment(String authorization, String orderNo) throws Exception {
        return mockMvc.perform(post("/api/payments").header(HttpHeaders.AUTHORIZATION, authorization)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"orderNo":"%s","channel":"MOCK","amount":1}
                        """.formatted(orderNo)));
    }

    private String responseNumber(ResultActions result, String field) throws Exception {
        String body = result.andExpect(status().isOk()).andExpect(jsonPath("$.data." + field).isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).get("data").get(field).asText();
    }

    private void assertPayment(ResultActions result, String paymentNo, String orderNo, String state, int amount)
            throws Exception {
        result.andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.paymentNo").value(paymentNo))
                .andExpect(jsonPath("$.data.orderNo").value(orderNo))
                .andExpect(jsonPath("$.data.amount").value(amount))
                .andExpect(jsonPath("$.data.status").value(state));
    }

    private void assertError(ResultActions result, ResultMatcher httpStatus, PayServiceErrorCode error) throws Exception {
        result.andExpect(httpStatus).andExpect(jsonPath("$.code").value(error.getCode()));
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
                case "/internal/skus/11" -> productChanged
                        ? "{\"id\":11,\"productId\":8,\"price\":9999,\"stock\":5,\"status\":1}"
                        : "{\"id\":11,\"productId\":8,\"price\":2500,\"stock\":5,\"status\":1}";
                case "/internal/skus/13" -> "{\"id\":13,\"productId\":9,\"price\":1000,\"stock\":5,\"status\":1}";
                case "/api/products/8" -> productChanged
                        ? "{\"id\":8,\"name\":\"改名商品\",\"status\":\"OFF\"}"
                        : "{\"id\":8,\"name\":\"交易商品\",\"status\":\"ON\"}";
                case "/api/products/9" -> "{\"id\":9,\"name\":\"另一商品\",\"status\":\"ON\"}";
                case "/internal/skus/11/deduct", "/internal/skus/13/deduct", "/internal/skus/11/restore" -> "true";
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
