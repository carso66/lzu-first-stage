package com.xingyun.training.product.server;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.xingyun.training.product.application.facade.cmd.ProductCmdFacade;
import com.xingyun.training.product.application.security.UserContext;
import com.xingyun.training.product.client.request.StockDeductRequest;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.LoginUser;
import com.xingyun.training.product.domain.service.TokenService;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:product_flow;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE")
@AutoConfigureMockMvc
class ProductFlowIntegrationTest {
    private static final LoginUser SELLER = new LoginUser(42L, 7L, "SELLER", "fixture-seller");
    private static final AtomicReference<String> SELLER_HEADER = new AtomicReference<>();
    private static final AtomicReference<String> ACCOUNT_HEADER = new AtomicReference<>();
    private static final HttpServer USER_SERVICE = startUserService();

    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper json;
    @Autowired private TokenService tokens;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private ProductCmdFacade commands;
    @Autowired private TransactionTemplate transactions;

    @DynamicPropertySource
    static void setUserUrl(DynamicPropertyRegistry registry) {
        registry.add("product.user-service.url", () -> "http://127.0.0.1:" + USER_SERVICE.getAddress().getPort());
    }

    @AfterAll
    static void stopUserService() {
        USER_SERVICE.stop(0);
    }

    @Test
    void swaggerExposesBearerAuthenticationAndBothTradingRoutes() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
                .andExpect(jsonPath("$.paths['/internal/skus/{skuId}'].get").exists())
                .andExpect(jsonPath("$.paths['/internal/skus/{skuId}/deduct'].post").exists());
    }

    @Test
    void completesAllTwelveRoutesAndForwardsTheBearerToken() throws Exception {
        String bearer = sellerToken();
        long root = category("服装", 0);
        long parent = category("上衣", root);
        long category = category("T恤", parent);
        ok(put("/api/categories/{id}", category), bearer, Map.of("sort", 5))
                .andExpect(jsonPath("$.data.sort").value(5));
        long template = body(ok(post("/api/attribute-templates"), bearer,
                Map.of("categoryId", category, "name", "颜色", "options", List.of("黑", "白"), "required", true)))
                .path("id").asLong();

        JsonNode tree = body(ok(get("/api/categories/tree"), bearer, null));
        JsonNode clothing = findById(tree, root);
        assertThat(clothing.path("children").get(0).path("children").get(0).path("level").asInt()).isEqualTo(3);
        ok(get("/api/attribute-templates").param("categoryId", Long.toString(category)), bearer, null)
                .andExpect(jsonPath("$.data[0].id").value(template));

        JsonNode product = body(ok(post("/api/products"), bearer,
                request("测试 T 恤", category, 7, Map.of("颜色", "黑"),
                        List.of(sku("M", 1), sku("L", 10)))));
        long productId = product.path("id").asLong();
        long skuId = product.path("skus").get(0).path("id").asLong();
        assertThat(product.path("status").asText()).isEqualTo("DRAFT");
        assertThat(product.path("skus").size()).isEqualTo(2);
        assertThat(SELLER_HEADER.get()).isEqualTo(bearer);
        assertThat(ACCOUNT_HEADER.get()).isEqualTo(bearer);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM sku WHERE product_id = ?", Integer.class, productId))
                .isEqualTo(2);

        ok(put("/api/products/{id}/on", productId), bearer, null);
        ok(get("/api/products/{id}", productId), bearer, null)
                .andExpect(jsonPath("$.data.status").value("ON"))
                .andExpect(jsonPath("$.data.attributes.颜色").value("黑"))
                .andExpect(jsonPath("$.data.skus.length()").value(2));
        ok(get("/api/products/page").param("page", "1").param("size", "1").param("status", "ON")
                .param("keyword", "T 恤").param("categoryId", Long.toString(category)), bearer, null)
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.list[0].id").value(productId));
        ok(get("/internal/skus/{skuId}", skuId), bearer, null)
                .andExpect(jsonPath("$.data.price").value(9900))
                .andExpect(jsonPath("$.data.stock").value(1))
                .andExpect(jsonPath("$.data.status").value(1));
        ok(post("/internal/skus/{skuId}/deduct", skuId), bearer, Map.of("quantity", 1))
                .andExpect(jsonPath("$.data").value(true));
        error(post("/internal/skus/{skuId}/deduct", skuId), bearer, Map.of("quantity", 1), 409, 4202);
        error(post("/internal/skus/{skuId}/deduct", Long.MAX_VALUE), bearer, Map.of("quantity", 1), 404, 4201);
        ok(put("/api/products/{id}/off", productId), bearer, null);
        ok(get("/api/products/{id}", productId), bearer, null).andExpect(jsonPath("$.data.status").value("OFF"));
        ok(get("/internal/skus/{skuId}", skuId), bearer, null)
                .andExpect(jsonPath("$.data.stock").value(0))
                .andExpect(jsonPath("$.data.status").value(0));
    }

    @Test
    void rejectsCyclesAndUpdatesDescendantLevelsOnValidMove() throws Exception {
        String bearer = sellerToken();
        long parent = category("环路父类目", 0);
        long child = category("环路子类目", parent);
        long leaf = category("环路孙类目", child);

        error(put("/api/categories/{id}", parent), bearer, Map.of("parentId", leaf), 400, 4003);
        error(put("/api/categories/{id}", child), bearer, Map.of("parentId", child), 400, 4003);
        error(post("/api/categories"), bearer, Map.of("name", "环路子类目", "parentId", parent), 409, 4002);

        assertThat(jdbc.queryForObject("SELECT level FROM category WHERE id = ?", Integer.class, leaf)).isEqualTo(3);
        ok(put("/api/categories/{id}", child), bearer, Map.of("parentId", 0))
                .andExpect(jsonPath("$.data.level").value(1));
        assertThat(jdbc.queryForObject("SELECT level FROM category WHERE id = ?", Integer.class, leaf)).isEqualTo(2);
    }

    @Test
    void rejectsInvalidInputsAndKeepsDraftWithOnlyDisabledSkusOffShelf() throws Exception {
        String bearer = sellerToken();
        long category = category("参数校验类目", 0);
        Map<String, Object> required = Map.of("categoryId", category, "name", "面料",
                "options", List.of("棉"), "required", true);
        ok(post("/api/attribute-templates"), bearer, required);
        error(post("/api/attribute-templates"), bearer, required, 409, 409);

        error(post("/api/products"), bearer, request("缺必填", category, 7, Map.of(), List.of(sku("M", 1))),
                400, 4004);
        error(post("/api/products"), bearer, request("属性选项错误", category, 7, Map.of("面料", "麻"),
                List.of(sku("M", 1))), 400, 400);
        error(post("/api/products"), bearer, request("小数价格", category, 7, Map.of("面料", "棉"),
                List.of(Map.of("spec", "M", "price", 99.5, "stock", 1))), 400, 400);
        error(post("/api/products"), bearer, request("零价格", category, 7, Map.of("面料", "棉"),
                List.of(Map.of("spec", "M", "price", 0, "stock", 1))), 400, 400);
        error(post("/api/products"), bearer, request("负库存", category, 7, Map.of("面料", "棉"),
                List.of(sku("M", -1))), 400, 400);
        error(post("/api/products"), bearer, request("规格状态不合法", category, 7, Map.of("面料", "棉"),
                List.of(Map.of("spec", "M", "price", 9900, "stock", 1, "status", 2))), 400, 400);
        error(post("/api/products"), bearer, request("空规格", category, 7, Map.of("面料", "棉"), List.of()),
                400, 400);
        error(get("/api/products/page").param("page", "0"), bearer, null, 400, 400);
        error(get("/api/products/-1"), bearer, null, 400, 400);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM product WHERE category_id = ?", Integer.class, category))
                .isZero();

        JsonNode product = body(ok(post("/api/products"), bearer,
                request("全禁用草稿", category, 7, Map.of("面料", "棉"),
                        List.of(Map.of("spec", "M", "price", 9900, "stock", 1, "status", 0)))));
        long productId = product.path("id").asLong();
        error(put("/api/products/{id}/on", productId), bearer, null, 400, 400);
        ok(get("/api/products/{id}", productId), bearer, null)
                .andExpect(jsonPath("$.data.status").value("DRAFT"));
        long skuId = product.path("skus").get(0).path("id").asLong();
        error(post("/internal/skus/{skuId}/deduct", skuId), bearer, Map.of("quantity", 0), 400, 400);
        error(post("/internal/skus/{skuId}/deduct", skuId), bearer, Map.of("quantity", 1), 409, 4202);
    }

    @Test
    void preservesAuthenticationAndUpstreamErrorsWithoutWritingProducts() throws Exception {
        String bearer = sellerToken();
        String buyer = "Bearer " + tokens.issue(new LoginUser(43L, 11L, "BUYER", "fixture-buyer"));
        long category = category("卖家校验类目", 0);
        error(get("/api/categories/tree"), null, null, 401, 401);
        error(get("/api/products/1"), "Bearer invalid", null, 401, 401);
        error(get("/internal/skus/1"), null, null, 401, 401);

        error(post("/api/products"), buyer, request("买家发布", category, 7, Map.of(), List.of(sku("M", 1))),
                403, 403);
        error(put("/api/products/1/on"), buyer, null, 403, 403);
        error(post("/api/products"), bearer, request("档案不归属", category, 8, Map.of(), List.of(sku("M", 1))),
                403, 403);
        error(post("/api/products"), bearer, request("上游不可用", category, 9, Map.of(), List.of(sku("M", 1))),
                503, 503);
        error(post("/api/products"), bearer, request("上游拒绝认证", category, 10, Map.of(), List.of(sku("M", 1))),
                401, 401);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM product WHERE category_id = ?", Integer.class, category))
                .isZero();
    }

    @Test
    void rollsBackSpuAndPreviouslyInsertedSkuWhenTheNextSkuFails() throws Exception {
        long category = category("回滚测试类目", 0);
        jdbc.execute("ALTER TABLE sku ADD CONSTRAINT chk_fixture_reject CHECK (spec <> 'reject-rollback')");
        try {
            long skuBefore = jdbc.queryForObject("SELECT COUNT(*) FROM sku", Long.class);

            error(post("/api/products"), sellerToken(),
                    request("事务回滚商品", category, 7, Map.of(), List.of(sku("M", 1), sku("reject-rollback", 1))),
                    500, 500);

            assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM product WHERE category_id = ?", Integer.class, category))
                    .isZero();
            assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM sku", Long.class)).isEqualTo(skuBefore);
        } finally {
            jdbc.execute("ALTER TABLE sku DROP CONSTRAINT chk_fixture_reject");
        }
    }

    @Test
    void tenIndependentTransactionsCompeteForOneItem() throws Exception {
        Fixture fixture = onShelf("并发扣库存商品");
        int competitors = 10;
        ExecutorService workers = Executors.newFixedThreadPool(competitors);
        CountDownLatch ready = new CountDownLatch(competitors);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<Integer>> attempts = new ArrayList<>();
            for (int i = 0; i < competitors; i++) {
                attempts.add(workers.submit(() -> {
                    ready.countDown();
                    assertThat(start.await(10, TimeUnit.SECONDS)).isTrue();
                    return deduct(fixture.skuId());
                }));
            }
            assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            List<Integer> results = new ArrayList<>();
            for (Future<Integer> attempt : attempts) {
                results.add(attempt.get(15, TimeUnit.SECONDS));
            }
            assertThat(results).containsExactlyInAnyOrder(0, 4202, 4202, 4202, 4202, 4202, 4202, 4202, 4202, 4202);
            assertThat(stock(fixture.skuId())).isZero();
        } finally {
            start.countDown();
            workers.shutdownNow();
        }
    }

    @Test
    void offShelfAndDeductionObserveTheOrderOfTheProductLock() throws Exception {
        Fixture offFirst = onShelf("下架先持有锁");
        Fixture deductionFirst = onShelf("扣减先持有锁");
        ExecutorService worker = Executors.newSingleThreadExecutor();
        try {
            Future<Integer> afterOff = transactions.execute(tx -> {
                lockProduct(offFirst.productId());
                Future<Integer> result = worker.submit(() -> deduct(offFirst.skuId()));
                offShelf(offFirst.productId());
                return result;
            });
            assertThat(afterOff.get(10, TimeUnit.SECONDS)).isEqualTo(4202);
            assertThat(stock(offFirst.skuId())).isEqualTo(1);

            Future<?> afterDeduction = transactions.execute(tx -> {
                lockProduct(deductionFirst.productId());
                Future<?> result = worker.submit(() -> offShelf(deductionFirst.productId()));
                assertThat(deduct(deductionFirst.skuId())).isZero();
                return result;
            });
            afterDeduction.get(10, TimeUnit.SECONDS);
            assertThat(stock(deductionFirst.skuId())).isZero();
            assertThat(jdbc.queryForObject("SELECT status FROM product WHERE id = ?", String.class,
                    deductionFirst.productId())).isEqualTo("OFF");
        } finally {
            worker.shutdownNow();
        }
    }

    private void lockProduct(long productId) {
        jdbc.queryForObject("SELECT id FROM product WHERE id = ? FOR UPDATE", Long.class, productId);
    }

    private void offShelf(long productId) {
        UserContext.set(SELLER);
        try {
            commands.offShelf(productId);
        } finally {
            UserContext.clear();
        }
    }

    private int deduct(long skuId) {
        StockDeductRequest request = new StockDeductRequest();
        request.setQuantity(1);
        try {
            assertThat(commands.deductStock(skuId, request)).isTrue();
            return ErrorCode.SUCCESS.getCode();
        } catch (BizException exception) {
            return exception.getCode();
        }
    }

    private int stock(long skuId) {
        return jdbc.queryForObject("SELECT stock FROM sku WHERE id = ?", Integer.class, skuId);
    }

    private Fixture onShelf(String name) throws Exception {
        long category = category(name + "类目", 0);
        String bearer = sellerToken();
        JsonNode product = body(ok(post("/api/products"), bearer,
                request(name, category, 7, Map.of(), List.of(sku("M", 1)))));
        long productId = product.path("id").asLong();
        ok(put("/api/products/{id}/on", productId), bearer, null);
        return new Fixture(productId, product.path("skus").get(0).path("id").asLong());
    }

    private long category(String name, long parentId) throws Exception {
        return body(ok(post("/api/categories"), sellerToken(), Map.of("name", name, "parentId", parentId)))
                .path("id").asLong();
    }

    private String sellerToken() {
        return "Bearer " + tokens.issue(SELLER);
    }

    private Map<String, Object> request(String name, long categoryId, long sellerId, Map<String, String> attributes,
                                        List<Map<String, Object>> skus) {
        return Map.of("name", name, "categoryId", categoryId, "sellerId", sellerId,
                "attributes", attributes, "skus", skus);
    }

    private Map<String, Object> sku(String spec, int stock) {
        return Map.of("spec", spec, "price", 9900, "stock", stock);
    }

    private JsonNode findById(JsonNode list, long id) {
        for (JsonNode node : list) {
            if (node.path("id").asLong() == id) {
                return node;
            }
        }
        throw new AssertionError("Missing id " + id + " in " + list);
    }

    private JsonNode body(ResultActions actions) throws Exception {
        return json.readTree(actions.andReturn().getResponse().getContentAsByteArray()).path("data");
    }

    private ResultActions ok(MockHttpServletRequestBuilder route, String bearer, Object body) throws Exception {
        return call(route, bearer, body).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0));
    }

    private void error(MockHttpServletRequestBuilder route, String bearer, Object body, int http, int code)
            throws Exception {
        call(route, bearer, body).andExpect(status().is(http)).andExpect(jsonPath("$.code").value(code));
    }

    private ResultActions call(MockHttpServletRequestBuilder route, String bearer, Object body) throws Exception {
        if (bearer != null) {
            route.header(HttpHeaders.AUTHORIZATION, bearer);
        }
        if (body != null) {
            route.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(body));
        }
        return mvc.perform(route);
    }

    private static HttpServer startUserService() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/api/", ProductFlowIntegrationTest::serveUserFixture);
            server.start();
            return server;
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    /** 用真实 HTTP 验证 Feign 的路径、JSON 解码和请求头。 */
    private static void serveUserFixture(HttpExchange exchange) throws IOException {
        try (exchange) {
            String header = exchange.getRequestHeaders().getFirst(HttpHeaders.AUTHORIZATION);
            String path = exchange.getRequestURI().getPath();
            String payload = "";
            int status = 200;
            switch (path) {
                case "/api/sellers/7" -> {
                    SELLER_HEADER.set(header);
                    payload = "{\"code\":0,\"data\":{\"sellerId\":7,\"accountId\":42,\"status\":1}}";
                }
                case "/api/sellers/8" ->
                        payload = "{\"code\":0,\"data\":{\"sellerId\":8,\"accountId\":999,\"status\":1}}";
                case "/api/sellers/9" -> status = 503;
                case "/api/sellers/10" -> status = 401;
                case "/api/accounts/42" -> {
                    ACCOUNT_HEADER.set(header);
                    payload = "{\"code\":0,\"data\":{\"accountId\":42,\"role\":\"SELLER\",\"status\":1}}";
                }
                default -> status = 404;
            }
            byte[] data = payload.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE);
            exchange.sendResponseHeaders(status, data.length == 0 ? -1 : data.length);
            exchange.getResponseBody().write(data);
        }
    }

    private record Fixture(long productId, long skuId) {
    }
}
