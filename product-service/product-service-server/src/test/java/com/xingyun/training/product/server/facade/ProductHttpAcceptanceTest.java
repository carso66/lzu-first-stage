package com.xingyun.training.product.server.facade;

import com.fasterxml.jackson.databind.JsonNode;
import com.xingyun.training.product.common.api.ApiResponse;
import com.xingyun.training.product.common.model.LoginUser;
import com.xingyun.training.product.domain.service.TokenService;
import com.xingyun.training.product.infrastructure.port.rpc.user.SellerResponse;
import com.xingyun.training.product.infrastructure.port.rpc.user.UserProxy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;
import static org.springframework.http.HttpMethod.*;

/** 通过真实 HTTP 请求验收商品服务，只模拟第一周卖家详情接口的响应。 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"spring.cloud.nacos.discovery.enabled=false", "server.address=127.0.0.1"})
class ProductHttpAcceptanceTest {
    @Autowired private TestRestTemplate http;
    @Autowired private TokenService tokens;
    @Autowired private JdbcTemplate jdbc;
    @MockBean private UserProxy users;

    private String seller;
    private String buyer;

    @DynamicPropertySource
    static void useLocalDatabase(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url",
                () -> "jdbc:h2:mem:w2_http;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE");
        registry.add("spring.datasource.driver-class-name", () -> "org.h2.Driver");
    }

    @BeforeEach
    void prepare() {
        // 服务端线程单独提交事务，测试方法上的 @Transactional 无法回滚这些数据。
        for (String table : List.of("sku", "product", "attribute_template", "category")) {
            jdbc.update("DELETE FROM " + table);
        }
        http.getRestTemplate().setRequestFactory(new JdkClientHttpRequestFactory());
        seller = tokens.issue(new LoginUser(10L, 3L, "SELLER", "卖家甲"));
        buyer = tokens.issue(new LoginUser(20L, 7L, "BUYER", "买家"));
        sellerProfile(10L, 3L, 1);
    }

    private void sellerProfile(long accountId, long sellerId, int status) {
        var profile = new SellerResponse();
        profile.setAccountId(accountId);
        profile.setSellerId(sellerId);
        profile.setStatus(status);
        when(users.detail(sellerId)).thenReturn(ApiResponse.success(profile));
    }

    private ResponseEntity<JsonNode> send(String token, HttpMethod method, String path, Object body) {
        var headers = new HttpHeaders();
        if (token != null) {
            headers.setBearerAuth(token);
        }
        return http.exchange(path, method, new HttpEntity<>(body, headers), JsonNode.class);
    }

    private JsonNode check(ResponseEntity<JsonNode> response, int status, int code) {
        var result = response.getBody();
        assertNotNull(result);
        assertEquals(status, response.getStatusCode().value(), result::toString);
        assertEquals(code, result.required("code").asInt(), result::toString);
        return result.path("data");
    }

    private JsonNode ok(HttpMethod method, String path, Object body) {
        return check(send(seller, method, path, body), 200, 0);
    }

    private long category(long parent, String name, int sort) {
        return ok(POST, "/api/categories", Map.of("parentId", parent, "name", name, "sort", sort))
                .required("id").asLong();
    }

    private Map<String, Object> template(long id, String name, boolean required, String... options) {
        return Map.of("categoryId", id, "name", name, "required", required,
                "skuDimension", required, "options", List.of(options));
    }

    private Map<String, Object> shirt(long id) {
        return Map.of("categoryId", id, "name", "纯棉短袖 T恤",
                "attributes", Map.of("颜色", "红色、蓝色", "尺码", "M、L"),
                "skus", List.of(Map.of("spec", "红色-M", "price", 9900, "stock", 1),
                        Map.of("spec", "蓝色-L", "price", 9900, "stock", 10)));
    }

    @Test
    void shouldBuildSortedTreeAndThreeTemplates() {
        // Arrange
        assertTrue(ok(GET, "/api/categories/tree", null).isEmpty());
        long root = category(0, "服装", 1);
        long tops = category(root, "上衣", 1);
        long id = category(tops, "T恤", 3);
        category(tops, "衬衫", 2);

        // Act
        ok(PUT, "/api/categories/" + id, Map.of("sort", 1));
        var clothing = ok(GET, "/api/categories/tree", null).required(0);
        var upper = clothing.required("children").required(0);
        var leaves = upper.required("children");
        ok(POST, "/api/attribute-templates", template(id, "颜色", true, "红色", "蓝色"));
        ok(POST, "/api/attribute-templates", template(id, "尺码", true, "M", "L"));
        ok(POST, "/api/attribute-templates", template(id, "面料", false, "纯棉"));
        var rules = ok(GET, "/api/attribute-templates?categoryId=" + id, null);

        // Assert
        assertEquals(1, clothing.required("level").asInt());
        assertEquals(2, upper.required("level").asInt());
        assertEquals(3, leaves.required(0).required("level").asInt());
        assertEquals("T恤", leaves.get(0).required("name").asText());
        assertEquals("衬衫", leaves.required(1).required("name").asText());
        assertEquals(3, rules.size());
        for (var rule : rules) {
            boolean required = !"面料".equals(rule.required("name").asText());
            assertEquals(required, rule.required("required").asBoolean());
            assertEquals(required, rule.required("skuDimension").asBoolean());
        }
    }

    @Test
    void shouldPublishSellAndTakeDownWithoutChangingOtherSku() {
        // Arrange
        long clothing = category(0, "服装", 1);
        long tops = category(clothing, "上衣", 1);
        long id = category(tops, "T恤", 1);
        ok(POST, "/api/attribute-templates", template(id, "颜色", true, "红色", "蓝色"));
        ok(POST, "/api/attribute-templates", template(id, "尺码", true, "M", "L"));
        ok(POST, "/api/attribute-templates", template(id, "面料", false, "纯棉"));
        var draft = ok(POST, "/api/products", shirt(id));
        String product = "/api/products/" + draft.required("id").asLong();
        String page = "/api/products/page?categoryId=" + id + "&status=";

        // Act
        var onShelf = ok(PUT, product + "/on", null);
        var detail = ok(GET, product, null);
        var listed = ok(GET, page + "ON", null);
        var skus = detail.required("skus");
        String red = "/internal/skus/" + skus.required(0).required("id").asLong();
        String blue = "/internal/skus/" + skus.required(1).required("id").asLong();
        var before = check(send(buyer, GET, red, null), 200, 0);
        check(send(seller, POST, red + "/deduct", Map.of("quantity", 1)), 403, 403);
        String accountOnly = tokens.issue(new LoginUser(21L, null, "BUYER", "仅账号"));
        check(send(accountOnly, POST, red + "/deduct", Map.of("quantity", 1)), 403, 403);
        var deducted = check(send(buyer, POST, red + "/deduct", Map.of("quantity", 1)), 200, 0);
        var after = check(send(buyer, GET, red, null), 200, 0);
        ok(PUT, product + "/off", null);

        // Assert
        assertEquals("DRAFT", draft.required("status").asText());
        assertEquals("ON", detail.required("status").asText());
        assertEquals(2, skus.size());
        assertEquals(1, listed.required("total").asInt());
        assertEquals(detail, listed.required("list").required(0));
        assertEquals(9900, before.required("price").asLong());
        assertEquals(1, before.required("stock").asInt());
        assertTrue(onShelf.isBoolean() && onShelf.booleanValue());
        assertTrue(deducted.asBoolean());
        assertEquals(0, after.required("stock").asInt());
        assertEquals(10, ok(GET, blue, null).required("stock").asInt());
        assertEquals(0, ok(GET, page + "ON", null).required("total").asInt());
        assertEquals("OFF", ok(GET, page + "OFF", null).required("list").required(0).required("status").asText());
        check(send(buyer, POST, blue + "/deduct", Map.of("quantity", 1)), 409, 4202);
    }

    @Test
    void shouldDocumentAndProtectEveryOperation() {
        // Arrange
        var docs = http.getForObject("/v3/api-docs", JsonNode.class);
        var paths = docs.required("paths");
        int count = 0;

        // Act
        for (var path : paths.properties()) {
            for (var operation : path.getValue().properties()) {
                var method = HttpMethod.valueOf(operation.getKey().toUpperCase(java.util.Locale.ROOT));
                String url = path.getKey().replace("{id}", "1").replace("{skuId}", "1");
                assertTrue(operation.getValue().required("security").required(0).has("bearerAuth"));
                check(send(null, method, url, null), 401, 401);
                check(send("invalid", method, url, null), 401, 401);
                count++;
            }
        }

        // Assert
        assertEquals(13, count);
        assertEquals("bearer", docs.at("/components/securitySchemes/bearerAuth/scheme").asText());
    }

    @Test
    void shouldRejectCyclesAndDuplicateNamesWithoutMovingNodes() {
        // Arrange
        long root = category(0, "服装", 1);
        long tops = category(root, "上衣", 1);
        long id = category(tops, "T恤", 1);
        long other = category(tops, "衬衫", 2);
        var color = template(id, "颜色", true, "红色");
        ok(POST, "/api/attribute-templates", color);
        var before = ok(GET, "/api/categories/tree", null);

        // Act
        for (long parent : List.of(root, id)) {
            check(send(seller, PUT, "/api/categories/" + root, Map.of("parentId", parent)), 400, 4003);
        }
        check(send(seller, POST, "/api/categories", Map.of("parentId", tops, "name", "T恤")), 409, 4002);
        check(send(seller, PUT, "/api/categories/" + other, Map.of("name", "T恤")), 409, 4002);
        check(send(seller, POST, "/api/attribute-templates", color), 409, 409);

        // Assert
        assertEquals(before, ok(GET, "/api/categories/tree", null));
        assertEquals(1, ok(GET, "/api/attribute-templates", null).size());
    }

    @Test
    void shouldRejectDisabledOrMismatchedSellerAndProtectProductOwnership() {
        // Arrange
        long id = category(0, "T恤", 1);
        var request = shirt(id);
        String other = tokens.issue(new LoginUser(11L, 4L, "SELLER", "卖家乙"));
        sellerProfile(11L, 4L, 1);

        // Act
        sellerProfile(10L, 3L, 0);
        check(send(seller, POST, "/api/products", request), 403, 403);
        sellerProfile(11L, 3L, 1);
        check(send(seller, POST, "/api/products", request), 403, 403);
        check(send(buyer, POST, "/api/products", request), 403, 403);
        sellerProfile(10L, 3L, 1);
        var draft = ok(POST, "/api/products", request);
        String product = "/api/products/" + draft.required("id").asLong();
        check(send(other, PUT, product + "/on", null), 403, 403);

        // Assert
        assertEquals("DRAFT", ok(GET, product, null).required("status").asText());
        assertEquals(1, ok(GET, "/api/products/page", null).required("total").asInt());
    }

    @Test
    void shouldRejectInvalidRequestsBeforeSaving() {
        // Arrange
        long id = category(0, "T恤", 1);
        ok(POST, "/api/attribute-templates", template(id, "颜色", true, "红色", "蓝色"));
        var request = new java.util.HashMap<>(shirt(id));
        request.put("attributes", Map.of("尺码", "M"));

        // Act
        check(send(seller, POST, "/api/products", request), 400, 4004);
        request.put("attributes", Map.of("颜色", "红色"));
        for (var sku : List.of(Map.of("price", 9900.5, "stock", 1), Map.of("price", 9900, "stock", -1),
                Map.of("price", 9900, "stock", 1.5), Map.of("price", -1, "stock", 1))) {
            request.put("skus", List.of(sku));
            check(send(seller, POST, "/api/products", request), 400, 400);
        }
        request.put("skus", List.of());
        check(send(seller, POST, "/api/products", request), 400, 400);
        request.put("skus", java.util.Collections.singletonList(null));
        check(send(seller, POST, "/api/products", request), 400, 400);
        check(send(seller, GET, "/api/products/page?size=abc", null), 400, 400);
        check(send(buyer, POST, "/internal/skus/1/deduct", Map.of("quantity", 1.5)), 400, 400);

        // Assert
        assertEquals(0, jdbc.queryForObject("SELECT count(*) FROM product", Integer.class));
        assertEquals(0, jdbc.queryForObject("SELECT count(*) FROM sku", Integer.class));
    }

    @Test
    void shouldKeepDraftWithNoEnabledSkuAndReportMissingSku() {
        // Arrange
        var draft = ok(POST, "/api/products", shirt(category(0, "T恤", 1)));
        long id = draft.required("id").asLong();
        jdbc.update("UPDATE sku SET status = 0 WHERE product_id = ?", id);

        // Act
        check(send(seller, PUT, "/api/products/" + id + "/on", null), 400, 400);
        check(send(buyer, POST, "/internal/skus/999999/deduct", Map.of("quantity", 1)), 404, 4201);

        // Assert
        assertEquals("DRAFT", ok(GET, "/api/products/" + id, null).required("status").asText());
    }

    @Test
    void tenBuyersShouldDeductTheLastUnitExactlyOnce() throws Exception {
        // Arrange
        var draft = ok(POST, "/api/products", shirt(category(0, "T恤", 1)));
        ok(PUT, "/api/products/" + draft.required("id").asLong() + "/on", null);
        String sku = "/internal/skus/" + draft.required("skus").required(0).required("id").asLong();
        var ready = new CountDownLatch(10);
        var start = new CountDownLatch(1);
        var requests = new ArrayList<Future<ResponseEntity<JsonNode>>>();

        // Act
        int success = 0;
        int rejected = 0;
        try (var pool = Executors.newFixedThreadPool(10)) {
            for (int i = 0; i < 10; i++) {
                requests.add(pool.submit(() -> {
                    ready.countDown();
                    assertTrue(start.await(10, TimeUnit.SECONDS));
                    return send(buyer, POST, sku + "/deduct", Map.of("quantity", 1));
                }));
            }
            assertTrue(ready.await(10, TimeUnit.SECONDS));
            start.countDown();
            for (var request : requests) {
                var response = request.get(15, TimeUnit.SECONDS);
                if (response.getStatusCode().is2xxSuccessful()) {
                    assertTrue(check(response, 200, 0).asBoolean());
                    success++;
                } else {
                    check(response, 409, 4202);
                    rejected++;
                }
            }
        }

        // Assert
        assertEquals(1, success);
        assertEquals(9, rejected);
        assertEquals(0, ok(GET, sku, null).required("stock").asInt());
    }
}
