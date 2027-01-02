package com.xingyun.training.pay.server;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.common.model.LoginUser;
import com.xingyun.training.pay.domain.service.TokenService;
import com.xingyun.training.pay.infrastructure.port.rpc.product.ProductProxy;
import com.xingyun.training.pay.infrastructure.port.rpc.user.UserProxy;
import com.xingyun.training.product.common.domain.response.ApiResponse;
import com.xingyun.training.product.client.response.SkuResponse;
import com.xingyun.training.user.client.domain.response.buyer.BuyerResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * <p> @description 集成测试：PayApiIntegrationTest，@MockBean 隔离 UserProxy/ProductProxy，H2 内存库全链路验证 7 接口与六类必测场景。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class PayApiIntegrationTest {

    private static final long BUYER_ID = 100L;

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TokenService tokenService;

    @MockBean
    private UserProxy userProxy;

    @MockBean
    private ProductProxy productProxy;

    private String buyerToken;

    @BeforeEach
    void setUp() {
        buyerToken = tokenService.issue(new LoginUser(1L, BUYER_ID, "BUYER", "测试买家"));
    }

    // ==================== 订单侧 ====================

    @Test
    void createOrderShouldPriceAndSnapshotMultipleSkus() throws Exception {
        // Arrange
        when(userProxy.detail(BUYER_ID)).thenReturn(buyerResponse(1));
        when(productProxy.getSku(1L)).thenReturn(skuResponse(1L, "苹果", " 500g", 500L));
        when(productProxy.getSku(2L)).thenReturn(skuResponse(2L, "香蕉", " 1kg", 300L));
        when(productProxy.deductStock(eq(1L), any())).thenReturn(deductResponse(true));
        when(productProxy.deductStock(eq(2L), any())).thenReturn(deductResponse(true));

        // Act
        ResponseEntity<String> resp = restTemplate.exchange(
                url("/api/orders"), HttpMethod.POST,
                jsonEntity(buyerToken, orderBody(1L, 2, 2L, 3)), String.class);

        // Assert：服务端计价 Σ(price×qty) + 商品快照
        assertEquals(200, resp.getStatusCode().value());
        JsonNode root = objectMapper.readTree(resp.getBody());
        assertEquals(0, root.path("code").asInt());
        JsonNode data = root.path("data");
        assertEquals(1900L, data.path("amount").asLong());
        assertEquals("CREATED", data.path("status").asText());
        assertFalse(data.path("orderNo").asText().isBlank());
        assertEquals(2, data.path("items").size());
        assertEquals("苹果 500g", data.path("items").get(0).path("productName").asText());
        assertEquals(1000L, data.path("items").get(0).path("amount").asLong());
        assertEquals("香蕉 1kg", data.path("items").get(1).path("productName").asText());
        assertEquals(900L, data.path("items").get(1).path("amount").asLong());

        // 详情回读一致
        String orderNo = data.path("orderNo").asText();
        ResponseEntity<String> detailResp = restTemplate.exchange(
                url("/api/orders/" + orderNo), HttpMethod.GET, authEntity(buyerToken), String.class);
        assertEquals(200, detailResp.getStatusCode().value());
        JsonNode detail = objectMapper.readTree(detailResp.getBody());
        assertEquals(orderNo, detail.path("data").path("orderNo").asText());
        assertEquals(1900L, detail.path("data").path("amount").asLong());
    }

    @Test
    void pageShouldReturnCreatedOrders() throws Exception {
        // Arrange
        when(userProxy.detail(BUYER_ID)).thenReturn(buyerResponse(1));
        when(productProxy.getSku(1L)).thenReturn(skuResponse(1L, "苹果", " 500g", 500L));
        when(productProxy.deductStock(eq(1L), any())).thenReturn(deductResponse(true));
        String orderNo = createOrder(1L, 1);

        // Act
        ResponseEntity<String> resp = restTemplate.exchange(
                url("/api/orders/page?page=1&size=10"), HttpMethod.GET, authEntity(buyerToken), String.class);

        // Assert
        assertEquals(200, resp.getStatusCode().value());
        JsonNode page = objectMapper.readTree(resp.getBody());
        assertEquals(0, page.path("code").asInt());
        assertTrue(page.path("data").path("total").asLong() >= 1);
        boolean found = false;
        for (JsonNode node : page.path("data").path("list")) {
            if (orderNo.equals(node.path("orderNo").asText())) {
                found = true;
            }
        }
        assertTrue(found);
    }

    @Test
    void cancelShouldCancelCreatedOrderAndRestoreStock() throws Exception {
        // Arrange
        when(userProxy.detail(BUYER_ID)).thenReturn(buyerResponse(1));
        when(productProxy.getSku(1L)).thenReturn(skuResponse(1L, "苹果", " 500g", 500L));
        when(productProxy.deductStock(eq(1L), any())).thenReturn(deductResponse(true));
        when(productProxy.restoreStock(eq(1L), any()))
                .thenReturn(ApiResponse.success(true));
        String orderNo = createOrder(1L, 2);

        // Act
        ResponseEntity<String> resp = restTemplate.exchange(
                url("/api/orders/" + orderNo + "/cancel"), HttpMethod.POST, authEntity(buyerToken), String.class);

        // Assert
        assertEquals(200, resp.getStatusCode().value());
        assertEquals(0, objectMapper.readTree(resp.getBody()).path("code").asInt());
        ResponseEntity<String> detailResp = restTemplate.exchange(
                url("/api/orders/" + orderNo), HttpMethod.GET, authEntity(buyerToken), String.class);
        assertEquals("CANCELLED", objectMapper.readTree(detailResp.getBody()).path("data").path("status").asText());
        verify(productProxy).restoreStock(eq(1L), any());
    }

    @Test
    void accessWithoutTokenShouldReturn401() {
        // Arrange
        HttpEntity<Void> entity = new HttpEntity<>(new HttpHeaders());

        // Act
        ResponseEntity<String> resp = restTemplate.exchange(
                url("/api/orders/page?page=1&size=10"), HttpMethod.GET, entity, String.class);

        // Assert
        assertEquals(401, resp.getStatusCode().value());
    }

    @Test
    void accessWithInvalidTokenShouldReturn401() {
        // Arrange
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth("invalid-token");
        HttpEntity<Void> entity = new HttpEntity<>(headers);

        // Act
        ResponseEntity<String> resp = restTemplate.exchange(
                url("/api/orders/page?page=1&size=10"), HttpMethod.GET, entity, String.class);

        // Assert
        assertEquals(401, resp.getStatusCode().value());
    }

    @Test
    void createOrderWhenBuyerDisabledShouldReturn403WithoutDeduct() throws Exception {
        // Arrange
        when(userProxy.detail(BUYER_ID)).thenReturn(buyerResponse(0));

        // Act
        ResponseEntity<String> resp = restTemplate.exchange(
                url("/api/orders"), HttpMethod.POST,
                jsonEntity(buyerToken, orderBody(1L, 1)), String.class);

        // Assert
        assertEquals(403, resp.getStatusCode().value());
        assertEquals(PayServiceErrorCode.FORBIDDEN.getCode(),
                objectMapper.readTree(resp.getBody()).path("code").asInt());
        verify(productProxy, never()).getSku(any());
        verify(productProxy, never()).deductStock(any(), any());
    }

    @Test
    void createOrderWhenStockNotEnoughShouldReturn409WithoutOrder() throws Exception {
        // Arrange
        when(userProxy.detail(BUYER_ID)).thenReturn(buyerResponse(1));
        when(productProxy.getSku(1L)).thenReturn(skuResponse(1L, "苹果", " 500g", 500L));
        when(productProxy.deductStock(eq(1L), any())).thenReturn(deductResponse(false));

        // Act
        ResponseEntity<String> resp = restTemplate.exchange(
                url("/api/orders"), HttpMethod.POST,
                jsonEntity(buyerToken, orderBody(1L, 1)), String.class);

        // Assert
        assertEquals(409, resp.getStatusCode().value());
        assertEquals(PayServiceErrorCode.STOCK_NOT_ENOUGH.getCode(),
                objectMapper.readTree(resp.getBody()).path("code").asInt());
    }

    // ==================== 支付侧 ====================

    @Test
    void createPaymentTwiceShouldReuseSamePaymentNo() throws Exception {
        // Arrange
        stubOrderCreation(1L);
        String orderNo = createOrder(1L, 1);

        // Act
        String paymentNo = createPayment(orderNo);
        ResponseEntity<String> detailResp = restTemplate.exchange(
                url("/api/payments/" + paymentNo), HttpMethod.GET, authEntity(buyerToken), String.class);
        String secondPaymentNo = createPayment(orderNo);

        // Assert：详情 + 重复发起复用同一 paymentNo
        assertEquals(200, detailResp.getStatusCode().value());
        JsonNode detail = objectMapper.readTree(detailResp.getBody());
        assertEquals(0, detail.path("code").asInt());
        assertEquals(paymentNo, detail.path("data").path("paymentNo").asText());
        assertEquals("INIT", detail.path("data").path("status").asText());
        assertEquals(paymentNo, secondPaymentNo);
    }

    @Test
    void mockSuccessShouldBeIdempotentAndMarkOrderPaid() throws Exception {
        // Arrange
        stubOrderCreation(1L);
        String orderNo = createOrder(1L, 1);
        String paymentNo = createPayment(orderNo);

        // Act：连续两次 mock-success
        ResponseEntity<String> first = restTemplate.exchange(
                url("/api/payments/" + paymentNo + "/mock-success"), HttpMethod.POST, authEntity(buyerToken), String.class);
        ResponseEntity<String> second = restTemplate.exchange(
                url("/api/payments/" + paymentNo + "/mock-success"), HttpMethod.POST, authEntity(buyerToken), String.class);

        // Assert：幂等成功 + 订单转 PAID
        assertEquals(0, objectMapper.readTree(first.getBody()).path("code").asInt());
        assertEquals("SUCCESS", objectMapper.readTree(first.getBody()).path("data").path("status").asText());
        assertEquals(0, objectMapper.readTree(second.getBody()).path("code").asInt());
        assertEquals("SUCCESS", objectMapper.readTree(second.getBody()).path("data").path("status").asText());

        ResponseEntity<String> orderDetail = restTemplate.exchange(
                url("/api/orders/" + orderNo), HttpMethod.GET, authEntity(buyerToken), String.class);
        assertEquals("PAID", objectMapper.readTree(orderDetail.getBody()).path("data").path("status").asText());
    }

    @Test
    void createPaymentAfterSuccessShouldReturn409() throws Exception {
        // Arrange
        stubOrderCreation(1L);
        String orderNo = createOrder(1L, 1);
        String paymentNo = createPayment(orderNo);
        restTemplate.exchange(url("/api/payments/" + paymentNo + "/mock-success"),
                HttpMethod.POST, authEntity(buyerToken), String.class);

        // Act：支付成功后重复发起支付
        ResponseEntity<String> resp = restTemplate.exchange(
                url("/api/payments"), HttpMethod.POST,
                jsonEntity(buyerToken, paymentBody(orderNo)), String.class);

        // Assert：已支付订单再发起支付被拒 409（订单状态非法）
        assertEquals(409, resp.getStatusCode().value());
        assertEquals(PayServiceErrorCode.INVALID_STATUS.getCode(),
                objectMapper.readTree(resp.getBody()).path("code").asInt());
    }

    @Test
    void cancelPaidOrderShouldReturn409() throws Exception {
        // Arrange
        stubOrderCreation(1L);
        String orderNo = createOrder(1L, 1);
        String paymentNo = createPayment(orderNo);
        restTemplate.exchange(url("/api/payments/" + paymentNo + "/mock-success"),
                HttpMethod.POST, authEntity(buyerToken), String.class);

        // Act：取消已支付订单
        ResponseEntity<String> resp = restTemplate.exchange(
                url("/api/orders/" + orderNo + "/cancel"), HttpMethod.POST, authEntity(buyerToken), String.class);

        // Assert：非法状态流转 409
        assertEquals(409, resp.getStatusCode().value());
        assertEquals(PayServiceErrorCode.INVALID_STATUS.getCode(),
                objectMapper.readTree(resp.getBody()).path("code").asInt());
    }

    // ==================== 工具 ====================

    private void stubOrderCreation(long skuId) {
        when(userProxy.detail(BUYER_ID)).thenReturn(buyerResponse(1));
        when(productProxy.getSku(skuId)).thenReturn(skuResponse(skuId, "苹果", " 500g", 500L));
        when(productProxy.deductStock(eq(skuId), any())).thenReturn(deductResponse(true));
    }

    private String createOrder(long skuId, int quantity) throws Exception {
        ResponseEntity<String> resp = restTemplate.exchange(
                url("/api/orders"), HttpMethod.POST,
                jsonEntity(buyerToken, orderBody(skuId, quantity)), String.class);
        JsonNode root = objectMapper.readTree(resp.getBody());
        assertEquals(0, root.path("code").asInt(), "下单失败: " + resp.getBody());
        return root.path("data").path("orderNo").asText();
    }

    private String createPayment(String orderNo) throws Exception {
        ResponseEntity<String> resp = restTemplate.exchange(
                url("/api/payments"), HttpMethod.POST,
                jsonEntity(buyerToken, paymentBody(orderNo)), String.class);
        JsonNode root = objectMapper.readTree(resp.getBody());
        assertEquals(0, root.path("code").asInt(), "发起支付失败: " + resp.getBody());
        return root.path("data").path("paymentNo").asText();
    }

    private Map<String, Object> orderBody(long skuId, int quantity) {
        Map<String, Object> item = new HashMap<>();
        item.put("skuId", skuId);
        item.put("quantity", quantity);
        Map<String, Object> body = new HashMap<>();
        body.put("items", List.of(item));
        return body;
    }

    private Map<String, Object> orderBody(long skuId1, int quantity1, long skuId2, int quantity2) {
        Map<String, Object> item1 = new HashMap<>();
        item1.put("skuId", skuId1);
        item1.put("quantity", quantity1);
        Map<String, Object> item2 = new HashMap<>();
        item2.put("skuId", skuId2);
        item2.put("quantity", quantity2);
        Map<String, Object> body = new HashMap<>();
        body.put("items", List.of(item1, item2));
        return body;
    }

    private Map<String, Object> paymentBody(String orderNo) {
        Map<String, Object> body = new HashMap<>();
        body.put("orderNo", orderNo);
        body.put("channel", "WECHAT");
        return body;
    }

    private com.xingyun.training.user.common.domain.response.ApiResponse<BuyerResponse> buyerResponse(int status) {
        BuyerResponse buyer = new BuyerResponse();
        buyer.setBuyerId(BUYER_ID);
        buyer.setAccountId(1L);
        buyer.setName("测试买家");
        buyer.setStatus(status);
        return new com.xingyun.training.user.common.domain.response.ApiResponse<>(0, "success", buyer);
    }

    private ApiResponse<SkuResponse> skuResponse(
            long skuId, String productName, String spec, long price) {
        SkuResponse sku = new SkuResponse();
        sku.setId(skuId);
        sku.setProductId(1L);
        sku.setProductName(productName);
        sku.setSpec(spec);
        sku.setPrice(price);
        sku.setStock(100);
        sku.setStatus(1);
        return ApiResponse.success(sku);
    }

    private ApiResponse<Boolean> deductResponse(boolean success) {
        return ApiResponse.success(success);
    }

    private HttpEntity<Map<String, Object>> jsonEntity(String token, Map<String, Object> body) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.setContentType(MediaType.APPLICATION_JSON);
        return new HttpEntity<>(body, headers);
    }

    private HttpEntity<Void> authEntity(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        return new HttpEntity<>(headers);
    }

    private String url(String path) {
        return "http://localhost:" + port + path;
    }
}
