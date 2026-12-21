package com.xingyun.training.product.server;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xingyun.training.product.application.security.CurrentSellerResolver;
import com.xingyun.training.product.application.security.UserContext;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.LoginUser;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.ability.user.SellerIdentity;
import com.xingyun.training.product.domain.aggregate.category.repository.CategoryRepository;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import com.xingyun.training.product.domain.service.CategoryDomainService;
import com.xingyun.training.product.domain.service.ProductDomainService;
import com.xingyun.training.product.domain.service.TokenService;
import com.xingyun.training.product.infrastructure.db.repository.ProductRepositoryImpl;
import com.xingyun.training.product.infrastructure.db.repository.SkuRepositoryImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 内部SKU真实HTTP处理链：Token拦截器、VO、Facade、Cmd事务与独立H2，额外验证HTTP并发10抢1。
 * 不手动安装登录态，不启动用户服务或注册Nacos；Spy默认执行真实组件。
 *
 * @author 训练项目组
 * @date 2026-12-21
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:w2_product_stock_http_test;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE;LOCK_TIMEOUT=15000",
        "spring.cloud.nacos.discovery.enabled=false",
        "spring.cloud.nacos.config.enabled=false",
        "app.user-service.url=http://127.0.0.1:1"
})
@AutoConfigureMockMvc
@Import(ProductPagePersistenceIntegrationTest.SqlCaptureConfiguration.class)
class ProductStockHttpIntegrationTest {
    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper json;
    @Autowired private TokenService tokens;
    @Autowired private CategoryRepository categories;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private ProductPagePersistenceIntegrationTest.SqlRecorder sql;
    @SpyBean private ProductRepositoryImpl products;
    @SpyBean private SkuRepositoryImpl skus;
    /** 默认真实组件，每个用例断言从未请求有效卖家；不是用永远成功的Mock替代身份。 */
    @SpyBean private CurrentSellerResolver sellers;
    private Product product;
    private Sku target;
    private Sku disabled;
    private String buyer;
    private String seller;

    /** 仅在独立测试库事先提交夹具，商品ON；所有HTTP登录态由生产拦截器安装。 */
    @BeforeEach
    void setUp() {
        assertNull(UserContext.get());
        assertFalse(TransactionSynchronizationManager.isActualTransactionActive());
        clearDatabase();
        Category category = categories.save(CategoryDomainService.create("T恤", null, 0));
        product = ProductDomainService.create("商品", category, SellerIdentity.of(10L, 200L), null,
                List.of(ProductDomainService.createSku(null, 0L, 2, 1)), List.of());
        product.setStatus(ProductStatus.ON);
        product = products.save(product);
        target = saveSku(" 红色/L ", 0L, 2, 1);
        disabled = saveSku(null, Long.MAX_VALUE, Integer.MAX_VALUE, 0);
        buyer = "Bearer " + tokens.issue(new LoginUser(90L, 888L, "BUYER", "买家"));
        // 此卖家并非商品归属方，内部扣减不应误套用本人上下架规则。
        seller = "Bearer " + tokens.issue(new LoginUser(900L, 800L, "SELLER", "其他卖家"));
        clearInvocations(products, skus, sellers);
        sql.clear();
    }

    /** 先验证生产拦截器/事务已清理，再清数据，避免测试清理掩盖泄漏。 */
    @AfterEach
    void tearDown() {
        try {
            assertNull(UserContext.get());
            assertFalse(TransactionSynchronizationManager.isActualTransactionActive());
            verifyNoInteractions(sellers);
        } finally {
            UserContext.clear();
            sql.stop();
            clearDatabase();
        }
    }

    /** 买家及其他卖家均可查询和扣减；成功为true并真正提交，主表和其他SKU不动。 */
    @ParameterizedTest
    @ValueSource(strings = {"BUYER", "SELLER"})
    void validTokensCanQueryAndDeductWithoutSellerOwnership(String role) throws Exception {
        String authorization = role.equals("BUYER") ? buyer : seller;
        Map<String, Object> beforeProduct = mainRow();
        Map<String, Object> beforeSku = skuRow(target.getId());
        Map<String, Object> beforeDisabled = skuRow(disabled.getId());
        JsonNode initial = lookup(target.getId(), authorization);
        assertEquals(target.getId().longValue(), initial.path("id").longValue());
        assertEquals(product.getId().longValue(), initial.path("productId").longValue());
        assertEquals(" 红色/L ", initial.path("spec").asText());
        assertTrue(initial.path("sellable").booleanValue());
        successfulDeduction(authorization, 1);
        assertEquals(1, lookup(target.getId(), authorization).path("stock").intValue());
        successfulDeduction(authorization, 1);
        JsonNode soldOut = lookup(target.getId(), authorization);
        assertEquals(0, soldOut.path("stock").intValue());
        assertFalse(soldOut.path("sellable").booleanValue());
        mvc.perform(deduction(target.getId().toString(), "{\"quantity\":1}", authorization))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value(4202));
        Map<String, Object> after = skuRow(target.getId());
        after.put("stock", beforeSku.get("stock"));
        after.put("updated_at", beforeSku.get("updated_at"));
        assertEquals(beforeSku, after);
        assertEquals(beforeProduct, mainRow());
        assertEquals(beforeDisabled, skuRow(disabled.getId()));
    }

    /** 全部正常状态均可查询；响应八字段且price为整数、sellable为boolean，不暴露内部字段。 */
    @ParameterizedTest
    @MethodSource("queryStates")
    void returnsUnavailableSkuNormallyAndPreservesEightFieldContract(String state, int enabled, int stock)
            throws Exception {
        jdbc.update("UPDATE product SET status=? WHERE id=?", state, product.getId());
        jdbc.update("UPDATE sku SET status=?,stock=? WHERE id=?", enabled, stock, target.getId());
        sql.clear();
        JsonNode data = lookup(target.getId(), buyer);
        assertEquals(state, data.path("productStatus").asText());
        assertEquals(enabled, data.path("status").intValue());
        assertEquals(stock, data.path("stock").intValue());
        assertTrue(data.path("sellable").isBoolean());
        assertEquals(state.equals("ON") && enabled == 1 && stock > 0, data.path("sellable").booleanValue());
        assertTrue(data.path("price").isIntegralNumber());
        Set<String> fields = new HashSet<>();
        data.fieldNames().forEachRemaining(fields::add);
        assertEquals(Set.of("id", "productId", "spec", "price", "stock", "status", "productStatus", "sellable"),
                fields);
        assertEquals(2, sql.selects().size());
        assertTrue(sql.selects().stream().noneMatch(statement -> statement.contains("for update")));
    }

    private static Stream<Arguments> queryStates() {
        return Stream.of("DRAFT", "ON", "OFF").flatMap(state -> Stream.of(0, 1)
                .flatMap(enabled -> Stream.of(0, 1).map(stock -> Arguments.of(state, enabled, stock))));
    }

    /** 禁用SKU照常可读，null描述、最大Long价格及最大Integer库存不丢失精度或被过滤。 */
    @Test
    void returnsDisabledSkuWithNullSpecAndExactMaximumNumbers() throws Exception {
        JsonNode data = lookup(disabled.getId(), buyer);
        assertTrue(data.has("spec"));
        assertTrue(data.path("spec").isNull());
        assertEquals(Long.MAX_VALUE, data.path("price").longValue());
        assertEquals(Integer.MAX_VALUE, data.path("stock").intValue());
        assertEquals(0, data.path("status").intValue());
        assertFalse(data.path("sellable").booleanValue());
    }

    /** 内部GET/POST都受真实Token拦截，无头、错误前缀、损坏或空Token均401且不查库。 */
    @ParameterizedTest
    @MethodSource("invalidAuthorizations")
    void rejectsUnauthorizedBeforeReadingAnyProductOrSku(boolean deduct, String authorization) throws Exception {
        MockHttpServletRequestBuilder request = deduct
                ? deduction(target.getId().toString(), "{\"quantity\":1}", authorization)
                : get(path(target.getId().toString()));
        if (!deduct && !authorization.isEmpty()) {
            request.header("Authorization", authorization);
        }
        mvc.perform(request).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value(401));
        assertTrue(sql.selects().isEmpty());
        verifyNoInteractions(products, skus);
    }

    private static Stream<Arguments> invalidAuthorizations() {
        return Stream.of(true, false).flatMap(deduct -> Stream.of("", "Basic invalid", "Bearer invalid", "Bearer ")
                .map(authorization -> Arguments.of(deduct, authorization)));
    }

    /** 非法/溢出路径400，合法正编号缺失404/4201；两个入口均不能改库存或报4101。 */
    @ParameterizedTest
    @MethodSource("invalidPaths")
    void rejectsInvalidOrMissingSkuPaths(boolean deduct, String id, boolean missing) throws Exception {
        MockHttpServletRequestBuilder request = deduct ? deduction(id, "{\"quantity\":1}", buyer)
                : get(path(id)).header("Authorization", buyer);
        mvc.perform(request).andExpect(status().is(missing ? 404 : 400))
                .andExpect(jsonPath("$.code").value(missing ? 4201 : 400));
        verify(skus, never()).deductStock(anyLong(), anyInt());
        verifyNoInteractions(products);
        if (!missing) {
            verifyNoInteractions(skus);
            assertTrue(sql.selects().isEmpty());
        }
    }

    private static Stream<Arguments> invalidPaths() {
        return Stream.of(true, false).flatMap(deduct -> Stream.of("0", "-1", "abc", "1.5",
                "9223372036854775808", Long.toString(Long.MAX_VALUE))
                .map(id -> Arguments.of(deduct, id, id.equals(Long.toString(Long.MAX_VALUE)))));
    }

    /** Bean Validation与真实Jackson共同拒绝坏请求；小数不得截断，溢出不得回绕。 */
    @ParameterizedTest
    @ValueSource(strings = {"", "null", "{}", "{\"quantity\":null}", "{\"quantity\":0}", "{\"quantity\":-1}",
            "{\"quantity\":-2147483648}", "{\"quantity\":1.5}", "{\"quantity\":1.0}",
            "{\"quantity\":2147483648}", "{\"quantity\":\"abc\"}", "{\"quantity\":true}",
            "{\"quantity\":[]}", "[]", "{"})
    void rejectsMalformedOrInvalidQuantityBeforeAnyRead(String body) throws Exception {
        mvc.perform(deduction(target.getId().toString(), body, buyer)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
        verifyNoInteractions(products, skus);
        assertTrue(sql.selects().isEmpty());
    }

    /** HTTP精确区分不可售403、余量不足4202与关系/数据损坏500，失败持久化快照不变。 */
    @ParameterizedTest
    @ValueSource(strings = {"DRAFT", "OFF", "disabled", "zero", "insufficient", "orphan", "corrupt"})
    void mapsBusinessAndCorruptDataFailuresWithoutWriting(String mode) throws Exception {
        int http;
        int code;
        switch (mode) {
            case "DRAFT", "OFF" -> {
                jdbc.update("UPDATE product SET status=? WHERE id=?", mode, product.getId());
                http = 403;
                code = 403;
            }
            case "disabled" -> {
                jdbc.update("UPDATE sku SET status=0 WHERE id=?", target.getId());
                http = 403;
                code = 403;
            }
            case "zero" -> {
                jdbc.update("UPDATE sku SET stock=0 WHERE id=?", target.getId());
                http = 409;
                code = 4202;
            }
            case "insufficient" -> {
                http = 409;
                code = 4202;
            }
            case "orphan" -> {
                jdbc.update("DELETE FROM product WHERE id=?", product.getId());
                http = 500;
                code = 500;
            }
            case "corrupt" -> {
                jdbc.update("UPDATE sku SET status=2 WHERE id=?", target.getId());
                http = 500;
                code = 500;
            }
            default -> throw new AssertionError(mode);
        }
        List<Map<String, Object>> beforeProduct = jdbc.queryForList("SELECT * FROM product");
        List<Map<String, Object>> beforeSku = jdbc.queryForList("SELECT * FROM sku ORDER BY id");
        String body = mode.equals("insufficient") ? "{\"quantity\":3}" : "{\"quantity\":1}";
        mvc.perform(deduction(target.getId().toString(), body, buyer)).andExpect(status().is(http))
                .andExpect(jsonPath("$.code").value(code));
        if (http == 500) {
            mvc.perform(get(path(target.getId().toString())).header("Authorization", buyer))
                    .andExpect(status().isInternalServerError()).andExpect(jsonPath("$.code").value(500));
        }
        assertEquals(beforeProduct, jdbc.queryForList("SELECT * FROM product"));
        assertEquals(beforeSku, jdbc.queryForList("SELECT * FROM sku ORDER BY id"));
    }

    /** HTTP也经过真实Cmd代理；UPDATE后抛错返回500，库存及更新时间完整回滚。 */
    @Test
    void rollsBackActualUpdateWhenHttpRequestFails() throws Exception {
        Map<String, Object> before = skuRow(target.getId());
        AtomicInteger completedWrites = new AtomicInteger();
        doAnswer(invocation -> {
            assertTrue(TransactionSynchronizationManager.isActualTransactionActive());
            assertEquals(Boolean.TRUE, invocation.callRealMethod());
            completedWrites.incrementAndGet();
            assertEquals(1, skuRow(target.getId()).get("stock"));
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }).when(skus).deductStock(target.getId(), 1);
        mvc.perform(deduction(target.getId().toString(), "{\"quantity\":1}", buyer))
                .andExpect(status().isInternalServerError()).andExpect(jsonPath("$.code").value(500));
        assertEquals(1, completedWrites.get());
        assertEquals(before, skuRow(target.getId()));
    }

    /** 十个请求均带真实买家Token并走入站拦截器/事务；每线程请求结束后无登录态残留。 */
    @Test
    void tenAuthenticatedHttpRequestsCompeteForOneUnit() throws Exception {
        jdbc.update("UPDATE sku SET stock=1 WHERE id=?", target.getId());
        ExecutorService workers = Executors.newFixedThreadPool(10);
        CountDownLatch ready = new CountDownLatch(10);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(10);
        List<Future<Integer>> results = new ArrayList<>();
        try {
            for (int index = 0; index < 10; index++) {
                results.add(workers.submit(() -> {
                    assertNull(UserContext.get());
                    ready.countDown();
                    try {
                        assertTrue(start.await(10, TimeUnit.SECONDS));
                        var response = mvc.perform(deduction(target.getId().toString(), "{\"quantity\":1}", buyer))
                                .andReturn().getResponse();
                        JsonNode envelope = json.readTree(response.getContentAsString(StandardCharsets.UTF_8));
                        int code = envelope.path("code").intValue();
                        assertEquals(code == 0 ? 200 : 409, response.getStatus());
                        if (code == 0) {
                            assertTrue(envelope.path("data").isBoolean());
                            assertTrue(envelope.path("data").booleanValue());
                        }
                        assertNull(UserContext.get());
                        assertFalse(TransactionSynchronizationManager.isActualTransactionActive());
                        return code;
                    } finally {
                        UserContext.clear();
                        done.countDown();
                    }
                }));
            }
            assertTrue(ready.await(10, TimeUnit.SECONDS));
            start.countDown();
            assertTrue(done.await(20, TimeUnit.SECONDS));
            int successes = 0;
            int rejected = 0;
            for (Future<Integer> result : results) {
                int code = result.get(5, TimeUnit.SECONDS);
                if (code == 0) {
                    successes++;
                } else {
                    assertEquals(4202, code);
                    rejected++;
                }
            }
            assertEquals(1, successes);
            assertEquals(9, rejected);
            assertEquals(0, skuRow(target.getId()).get("stock"));
        } finally {
            start.countDown();
            workers.shutdown();
            if (!workers.awaitTermination(20, TimeUnit.SECONDS)) {
                workers.shutdownNow();
                assertTrue(workers.awaitTermination(5, TimeUnit.SECONDS));
            }
        }
    }

    /** 实际OpenAPI列出12个业务方法，内部GET无请求体、POST数量约束与八字段响应明确。 */
    @Test
    void documentsBothInternalContractsAndAllTwelveBusinessOperations() throws Exception {
        String content = mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        JsonNode document = json.readTree(content);
        JsonNode lookup = document.path("paths").path("/internal/skus/{skuId}").path("get");
        JsonNode deduct = document.path("paths").path("/internal/skus/{skuId}/deduct").path("post");
        assertEquals("查询内部SKU", lookup.path("summary").asText());
        assertEquals("扣减SKU库存", deduct.path("summary").asText());
        assertEquals("内部SKU接口", lookup.path("tags").get(0).asText());
        assertEquals("内部SKU接口", deduct.path("tags").get(0).asText());
        assertFalse(lookup.has("requestBody"));
        assertTrue(deduct.path("requestBody").path("required").booleanValue());
        for (JsonNode operation : List.of(lookup, deduct)) {
            JsonNode parameter = operation.path("parameters").get(0);
            assertEquals("skuId", parameter.path("name").asText());
            assertTrue(parameter.path("required").booleanValue());
            assertEquals("int64", parameter.path("schema").path("format").asText());
        }
        JsonNode request = resolve(document, deduct.path("requestBody").path("content")
                .path("application/json").path("schema"));
        assertEquals("quantity", request.path("required").get(0).asText());
        assertEquals("int32", request.path("properties").path("quantity").path("format").asText());
        assertEquals(1, request.path("properties").path("quantity").path("minimum").intValue());
        JsonNode envelope = resolve(document, lookup.path("responses").path("200").path("content")
                .elements().next().path("schema"));
        JsonNode data = resolve(document, envelope.path("properties").path("data"));
        assertEquals(8, data.path("properties").size());
        assertEquals("boolean", data.path("properties").path("sellable").path("type").asText());
        assertEquals("int64", data.path("properties").path("price").path("format").asText());
        assertTrue(document.path("security").get(0).path("bearerAuth").isArray());
        int operations = 0;
        var paths = document.path("paths").fields();
        while (paths.hasNext()) {
            var entry = paths.next();
            if (entry.getKey().startsWith("/api/") || entry.getKey().startsWith("/internal/")) {
                for (String method : List.of("get", "post", "put", "delete", "patch")) {
                    if (entry.getValue().has(method)) {
                        operations++;
                    }
                }
            }
        }
        assertEquals(12, operations);
    }

    private JsonNode resolve(JsonNode document, JsonNode schema) {
        return schema.has("$ref") ? document.at(schema.path("$ref").asText().substring(1)) : schema;
    }

    private JsonNode lookup(Long id, String authorization) throws Exception {
        String content = mvc.perform(get(path(id.toString())).header("Authorization", authorization))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        JsonNode response = json.readTree(content);
        assertEquals("success", response.path("message").asText());
        return response.path("data");
    }

    private void successfulDeduction(String authorization, int quantity) throws Exception {
        mvc.perform(deduction(target.getId().toString(), "{\"quantity\":" + quantity + "}", authorization))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.message").value("success")).andExpect(jsonPath("$.data").value(true));
    }

    private MockHttpServletRequestBuilder deduction(String id, String body, String authorization) {
        MockHttpServletRequestBuilder request = post(path(id) + "/deduct")
                .contentType(MediaType.APPLICATION_JSON).content(body);
        return authorization.isEmpty() ? request : request.header("Authorization", authorization);
    }

    private String path(String id) {
        return "/internal/skus/" + id;
    }

    private Sku saveSku(String spec, Long price, Integer stock, int status) {
        Sku sku = ProductDomainService.createSku(spec, price, stock, status);
        sku.setProductId(product.getId());
        return skus.save(sku);
    }

    private Map<String, Object> mainRow() {
        return jdbc.queryForMap("SELECT * FROM product WHERE id=?", product.getId());
    }

    private Map<String, Object> skuRow(Long id) {
        return jdbc.queryForMap("SELECT * FROM sku WHERE id=?", id);
    }

    private void clearDatabase() {
        jdbc.update("DELETE FROM sku");
        jdbc.update("DELETE FROM product");
        jdbc.update("DELETE FROM attribute_template");
        jdbc.update("DELETE FROM category");
    }
}
