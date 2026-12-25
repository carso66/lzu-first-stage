package com.xingyun.training.pay.server;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.xingyun.training.pay.common.api.ErrorCode;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.domain.ability.product.ProductAbility;
import com.xingyun.training.pay.domain.ability.product.StockDeductionUnknownException;
import com.xingyun.training.pay.domain.ability.user.UserAbility;
import com.xingyun.training.pay.domain.valueobject.BuyerInfo;
import com.xingyun.training.pay.domain.valueobject.SkuInfo;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 用仅监听回环地址的 HTTP 替身验证真实 Feign 客户端。
 * <p>W3 本轮第 8 步新增。
 *
 * @author 唐荣君
 * @date 2026-12-25
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE, properties = {
        "spring.datasource.url=jdbc:h2:mem:pay_step8_feign;MODE=MySQL;DATABASE_TO_LOWER=TRUE",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.sql.init.mode=always",
        "spring.cloud.nacos.config.enabled=false",
        "spring.cloud.nacos.discovery.enabled=false",
        "spring.cloud.discovery.enabled=false"
})
class PayUpstreamIntegrationTest {

    /** 供每个测试使用的模拟响应队列。 */
    private static final Queue<StubReply> REPLIES = new ConcurrentLinkedQueue<>();

    /** 只记录本地测试请求，不包含真实凭证。 */
    private static final Queue<SeenRequest> REQUESTS = new ConcurrentLinkedQueue<>();

    /** 动态端口的本地 HTTP 替身。 */
    private static final HttpServer STUB = startStub();

    /** 模拟当前请求的 Authorization 值。 */
    private static final String AUTHORIZATION = "Bearer w3-test-token";

    /** 装配后的用户域能力。 */
    @Autowired
    private UserAbility users;

    /** 装配后的商品域能力。 */
    @Autowired
    private ProductAbility products;

    /** 让两个真实 Feign 客户端指向本地替身。 */
    @DynamicPropertySource
    static void upstreamUrls(DynamicPropertyRegistry registry) {
        String url = "http://127.0.0.1:" + STUB.getAddress().getPort();
        registry.add("spring.cloud.openfeign.client.config.payUserProxy.url", () -> url);
        registry.add("spring.cloud.openfeign.client.config.payProductProxy.url", () -> url);
    }

    /** 准备独立的响应和模拟请求上下文。 */
    @BeforeEach
    void prepareRequest() {
        REPLIES.clear();
        REQUESTS.clear();
        var request = new MockHttpServletRequest();
        request.addHeader(HttpHeaders.AUTHORIZATION, AUTHORIZATION);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }

    /** 清理线程绑定的请求。 */
    @AfterEach
    void clearRequest() {
        RequestContextHolder.resetRequestAttributes();
    }

    /** 关闭本地 HTTP 替身。 */
    @AfterAll
    static void stopStub() {
        STUB.stop(0);
    }

    @Test
    void forwardsAuthorizationAndMapsBuyerIdSeparatelyFromAccountId() {
        // Arrange
        REPLIES.add(new StubReply(200, """
                {"code":0,"data":{"buyerId":41,"accountId":900,"name":"买家 A","status":0,"phone":"123"}}
                """));

        // Act
        BuyerInfo buyer = users.getBuyer(41L);

        // Assert
        assertThat(buyer.getBuyerId()).isEqualTo(41L);
        assertThat(buyer.getAccountId()).isEqualTo(900L);
        assertThat(buyer.getStatus()).isEqualTo(BuyerInfo.DISABLED);
        assertThat(REQUESTS).containsExactly(new SeenRequest("GET", "/api/buyers/41", List.of(AUTHORIZATION), ""));
    }

    @Test
    void mapsBuyerNotFoundAndRejectsMismatchedBuyerData() {
        // Arrange
        REPLIES.add(new StubReply(404, """
                {"code":2001,"message":"买家不存在"}
                """));
        REPLIES.add(new StubReply(200, """
                {"code":0,"data":{"buyerId":99,"status":1}}
                """));

        // Act / Assert
        assertBizCode(() -> users.getBuyer(41L), ErrorCode.NOT_FOUND);
        assertBizCode(() -> users.getBuyer(41L), ErrorCode.INTERNAL_ERROR);
    }

    @Test
    void combinesSkuPriceAndProductNameAndForwardsTokenToBothReadsAndDeduction() {
        // Arrange
        REPLIES.add(skuReply(1, 8));
        REPLIES.add(new StubReply(200, """
                {"code":0,"data":{"id":201,"name":"商品 A","status":"ON","skus":[]}}
                """));
        REPLIES.add(new StubReply(200, """
                {"code":0,"data":true}
                """));

        // Act
        SkuInfo sku = products.getSku(101L);
        boolean deducted = products.deductStock(101L, 2);

        // Assert
        assertThat(sku.getSkuId()).isEqualTo(101L);
        assertThat(sku.getProductId()).isEqualTo(201L);
        assertThat(sku.getProductName()).isEqualTo("商品 A");
        assertThat(sku.getPrice()).isEqualTo(1000L);
        assertThat(sku.getStock()).isEqualTo(8);
        assertThat(sku.getStatus()).isEqualTo(SkuInfo.SALEABLE);
        assertThat(deducted).isTrue();
        assertThat(REQUESTS).containsExactly(
                new SeenRequest("GET", "/internal/skus/101", List.of(AUTHORIZATION), ""),
                new SeenRequest("GET", "/api/products/201", List.of(AUTHORIZATION), ""),
                new SeenRequest("POST", "/internal/skus/101/deduct", List.of(AUTHORIZATION), "{\"quantity\":2}"));
    }

    @Test
    void rejectsFractionalSkuPriceInsteadOfTruncatingIt() {
        // Arrange
        REPLIES.add(new StubReply(200, """
                {"code":0,"data":{"id":101,"productId":201,"price":1000.5,"stock":3,"status":1}}
                """));

        // Act / Assert
        assertBizCode(() -> products.getSku(101L), ErrorCode.INTERNAL_ERROR);
        assertThat(REQUESTS).extracting(SeenRequest::path).containsExactly("/internal/skus/101");
    }

    @Test
    void productDetailCanConfirmThatTheSkuIsNoLongerForSale() {
        // Arrange
        REPLIES.add(skuReply(1, 8));
        REPLIES.add(new StubReply(200, """
                {"code":0,"data":{"id":201,"name":"商品 A","status":"OFF"}}
                """));

        // Act / Assert
        assertThat(products.getSku(101L).getStatus()).isEqualTo(SkuInfo.NOT_SALEABLE);
    }

    @ParameterizedTest
    @CsvSource({"1,1,5102", "0,8,400", "1,8,500"})
    void rechecksSharedConflictCodeWithoutRepeatingTheDeduction(int status, int stock, int expectedCode) {
        // Arrange
        REPLIES.add(new StubReply(409, """
                {"code":4202,"message":"库存不足"}
                """));
        REPLIES.add(skuReply(status, stock));

        // Act / Assert
        assertThatThrownBy(() -> products.deductStock(101L, 2))
                .isExactlyInstanceOf(BizException.class)
                .satisfies(error -> assertThat(((BizException) error).getCode()).isEqualTo(expectedCode));
        assertThat(REQUESTS).extracting(SeenRequest::method).containsExactly("POST", "GET");
    }

    @Test
    void distinguishesMissingSkuFromStockShortage() {
        // Arrange
        REPLIES.add(new StubReply(404, """
                {"code":4201,"message":"SKU 不存在"}
                """));

        // Act / Assert
        assertBizCode(() -> products.deductStock(101L, 2), ErrorCode.PARAM_ERROR);
        assertThat(REQUESTS).extracting(SeenRequest::method).containsExactly("POST");
    }

    @ParameterizedTest
    @ValueSource(strings = {"{\"data\":true}", "{\"code\":0}", "{\"code\":0,\"data\":false}",
            "{\"code\":0,\"data\":\"true\"}", "invalid json"})
    void treatsUnconfirmedDeductionResponsesAsUnknown(String body) {
        // Arrange
        REPLIES.add(new StubReply(200, body));

        // Act / Assert
        assertThatThrownBy(() -> products.deductStock(101L, 2))
                .isExactlyInstanceOf(StockDeductionUnknownException.class);
        assertThat(REQUESTS).extracting(SeenRequest::method).containsExactly("POST");
    }

    @Test
    void doesNotRetryAfterConnectionClosesWithoutAResponse() {
        // Arrange
        REPLIES.add(new StubReply(0, ""));

        // Act / Assert
        assertThatThrownBy(() -> products.deductStock(101L, 2))
                .isInstanceOfSatisfying(StockDeductionUnknownException.class,
                        error -> assertThat(error.getCode()).isEqualTo(ErrorCode.INTERNAL_ERROR.getCode()));
        assertThat(REQUESTS).extracting(SeenRequest::method).containsExactly("POST");
    }

    @Test
    void unavailableUpstreamIsASystemFailureAndDoesNotReusePreviousAuthorization() {
        // Arrange
        REPLIES.add(new StubReply(503, """
                {"code":503,"message":"服务不可用"}
                """));
        RequestContextHolder.resetRequestAttributes();

        // Act / Assert
        assertBizCode(() -> users.getBuyer(41L), ErrorCode.INTERNAL_ERROR);
        assertThat(REQUESTS).containsExactly(new SeenRequest("GET", "/api/buyers/41", List.of(), ""));
    }

    /** 断言支付域业务错误码。 */
    private static void assertBizCode(ThrowingCallable action, ErrorCode code) {
        assertThatThrownBy(action).isInstanceOfSatisfying(BizException.class,
                exception -> assertThat(exception.getCode()).isEqualTo(code.getCode()));
    }

    /** 构造商品域的 SKU 查询响应。 */
    private static StubReply skuReply(int status, int stock) {
        return new StubReply(200, """
                {"code":0,"data":{"id":101,"productId":201,"price":1000,"stock":%d,"status":%d,"spec":"黑色"}}
                """.formatted(stock, status));
    }

    /** 启动回环 HTTP 替身，端口由系统分配。 */
    private static HttpServer startStub() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/", PayUpstreamIntegrationTest::respond);
            server.start();
            return server;
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    /** 记录收到的请求并返回当前预设的响应。 */
    private static void respond(HttpExchange exchange) throws IOException {
        try (exchange) {
            List<String> headers = exchange.getRequestHeaders().get(HttpHeaders.AUTHORIZATION);
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            REQUESTS.add(new SeenRequest(exchange.getRequestMethod(), exchange.getRequestURI().getPath(),
                    headers == null ? List.of() : List.copyOf(headers), body));
            StubReply reply = REPLIES.poll();
            if (reply == null) {
                exchange.sendResponseHeaders(500, -1);
            } else if (reply.status() != 0) {
                byte[] content = reply.body().getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set(HttpHeaders.CONTENT_TYPE, "application/json");
                exchange.sendResponseHeaders(reply.status(), content.length);
                exchange.getResponseBody().write(content);
            }
        }
    }

    /** 本地替身预定的 HTTP 响应，状态零表示直接断开连接。 */
    private record StubReply(int status, String body) {
    }

    /** 本地替身收到的请求字段。 */
    private record SeenRequest(String method, String path, List<String> authorization, String body) {
    }
}
