package com.xingyun.training.product.server;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import com.xingyun.training.product.application.security.UserContext;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.common.model.LoginUser;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.ability.user.SellerIdentity;
import com.xingyun.training.product.domain.aggregate.attribute.repository.AttributeTemplateRepository;
import com.xingyun.training.product.domain.aggregate.category.repository.CategoryRepository;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import com.xingyun.training.product.domain.service.AttributeTemplateDomainService;
import com.xingyun.training.product.domain.service.CategoryDomainService;
import com.xingyun.training.product.domain.service.ProductDomainService;
import com.xingyun.training.product.domain.service.TokenService;
import com.xingyun.training.product.infrastructure.db.repository.ProductRepositoryImpl;
import com.xingyun.training.product.infrastructure.db.repository.SkuRepositoryImpl;
import org.junit.jupiter.api.AfterAll;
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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 上下架真实入站鉴权、Controller、应用事务、Feign网络及独立H2的端到端测试。
 * 无外层测试事务，不手动设置登录上下文；用户侧为随机端口协议服务器，不是真实用户应用。
 *
 * @author 训练项目组
 * @date 2026-12-21
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:w2_product_shelf_http_test;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE",
        "spring.cloud.nacos.discovery.enabled=false",
        "spring.cloud.nacos.config.enabled=false"
})
@AutoConfigureMockMvc
@Import(ProductPagePersistenceIntegrationTest.SqlCaptureConfiguration.class)
class ProductShelfHttpIntegrationTest {
    private static final String SUCCESS = "{\"code\":0,\"message\":\"success\",\"data\":{\"accountId\":10,\"sellerId\":200}}";
    private static final AtomicReference<Reply> REPLY = new AtomicReference<>();
    private static final AtomicInteger CALLS = new AtomicInteger();
    private static final AtomicReference<String> AUTHORIZATION = new AtomicReference<>();
    private static final ExecutorService NETWORK = Executors.newCachedThreadPool();
    private static final HttpServer UPSTREAM = startUpstream();
    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper json;
    @Autowired private TokenService tokens;
    @Autowired private CategoryRepository categories;
    @Autowired private AttributeTemplateRepository templates;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private ProductPagePersistenceIntegrationTest.SqlRecorder sql;
    /** 默认执行真实仓储，只有回滚用例在真实UPDATE完成之后注入异常。 */
    @SpyBean private ProductRepositoryImpl products;
    @SpyBean private SkuRepositoryImpl skus;
    private Product product;
    private Category category;
    private String seller;
    private String buyer;

    @DynamicPropertySource
    static void upstreamUrl(DynamicPropertyRegistry registry) {
        registry.add("app.user-service.url", () -> "http://127.0.0.1:" + UPSTREAM.getAddress().getPort());
    }

    /** 在生产用例事务外提交夹具，以真实Token进入拦截器，账号/用户/卖家编号故意不同。 */
    @BeforeEach
    void setUp() {
        assertNull(UserContext.get());
        assertFalse(TransactionSynchronizationManager.isActualTransactionActive());
        clearDatabase();
        REPLY.set(new Reply(200, SUCCESS));
        CALLS.set(0);
        AUTHORIZATION.set(null);
        Category parent = categories.save(CategoryDomainService.create("服装", null, 0));
        category = categories.save(CategoryDomainService.create("T恤", parent, 0));
        templates.save(AttributeTemplateDomainService.create(parent, "父类必填不继承", null, false, true));
        templates.save(AttributeTemplateDomainService.create(category, "面料", null, false, true));
        product = products.save(ProductDomainService.create("纯棉T恤", category, SellerIdentity.of(10L, 200L),
                Map.of("面料", "棉", "额外属性", "保留"),
                List.of(ProductDomainService.createSku(null, 0L, 0, 1)), List.of()));
        saveSku(0L, 0, 1);
        saveSku(Long.MAX_VALUE, Integer.MAX_VALUE, 0);
        seller = "Bearer " + tokens.issue(new LoginUser(10L, 999L, "SELLER", "卖家"));
        buyer = "Bearer " + tokens.issue(new LoginUser(90L, 888L, "BUYER", "买家"));
        clearInvocations(products, skus);
        sql.clear();
    }

    /** 先断言真实拦截器清理登录态，再清夹具；不能靠测试先清理来掩盖身份泄漏。 */
    @AfterEach
    void tearDown() {
        try {
            assertNull(UserContext.get());
            assertFalse(TransactionSynchronizationManager.isActualTransactionActive());
        } finally {
            UserContext.clear();
            sql.stop();
            clearDatabase();
        }
    }

    @AfterAll
    static void stopUpstream() {
        UPSTREAM.stop(0);
        NETWORK.shutdownNow();
    }

    /** HTTP无请求体正常上架/下架，成功null信封，详情及分页可以立即看到提交后的状态。 */
    @Test
    void changesStateViaHttpAndBuyerSeesCommittedDetailsAndFilteredPage() throws Exception {
        Map<String, Object> before = mainRow();
        List<Map<String, Object>> beforeSkus = skuRows();
        successful("on");
        assertEquals("ON", mainRow().get("status"));
        successful("off");
        assertEquals("OFF", mainRow().get("status"));
        assertEquals(2, CALLS.get());
        assertEquals(seller, AUTHORIZATION.get());
        Map<String, Object> after = mainRow();
        after.put("status", before.get("status"));
        after.put("updated_at", before.get("updated_at"));
        assertEquals(before, after);
        assertEquals(beforeSkus, skuRows());
        mvc.perform(get("/api/products/" + product.getId()).header("Authorization", buyer))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("OFF"))
                .andExpect(jsonPath("$.data.skus.length()").value(2));
        mvc.perform(get("/api/products/page").param("status", "OFF").header("Authorization", buyer))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.list[0].id").value(product.getId()));
        assertEquals(2, CALLS.get(), "读详情和分页不能重新验证发布资格");
    }

    /** 重复ON仍复检、重复OFF仍验身份，均成功但不执行UPDATE或改时间。 */
    @ParameterizedTest
    @ValueSource(strings = {"on", "off"})
    void repeatedActionDoesNotWriteAndStillRevalidatesSeller(String action) throws Exception {
        jdbc.update("UPDATE product SET status=?,updated_at=1234 WHERE id=?", action.equals("on") ? "ON" : "OFF",
                product.getId());
        Map<String, Object> before = mainRow();
        successful(action);
        assertEquals(before, mainRow());
        assertEquals(1, CALLS.get());
        verify(products, never()).updateStatus(any(), any());
        if (action.equals("off")) {
            verifyNoInteractions(skus);
        } else {
            verify(skus).findByProductId(product.getId());
        }
    }

    /** 无Token/无效Token均401，买家Token403，全部在远程调用和商品读取之前失败。 */
    @ParameterizedTest
    @ValueSource(strings = {"on", "off"})
    void rejectsAnonymousInvalidTokenAndBuyerBeforeRemoteOrDatabase(String action) throws Exception {
        mvc.perform(put(path(product.getId().toString(), action)))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value(401));
        mvc.perform(put(path(product.getId().toString(), action)).header("Authorization", "Bearer invalid"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value(401));
        mvc.perform(put(path(product.getId().toString(), action)).header("Authorization", buyer))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(403));
        assertEquals(0, CALLS.get());
        verifyNoInteractions(products, skus);
        assertTrue(sql.selects().isEmpty());
    }

    /** 商品属于另一真实sellerId，即使Token角色为SELLER也无权上下架。 */
    @ParameterizedTest
    @ValueSource(strings = {"on", "off"})
    void rejectsOtherSellersProductAndKeepsAllRows(String action) throws Exception {
        jdbc.update("UPDATE product SET seller_id=10 WHERE id=?", product.getId());
        Map<String, Object> before = mainRow();
        List<Map<String, Object>> beforeSkus = skuRows();
        rejected(action, 403, 403);
        assertEquals(before, mainRow());
        assertEquals(beforeSkus, skuRows());
        assertEquals(1, CALLS.get());
        verify(products, never()).updateStatus(any(), any());
        verifyNoInteractions(skus);
    }

    /** 正数不存在404/4101；非正、非数字、小数及Long溢出400，非法输入不查远程身份。 */
    @ParameterizedTest
    @MethodSource("invalidPaths")
    void rejectsInvalidOrMissingProductIds(String action, String id, boolean missing) throws Exception {
        mvc.perform(put(path(id, action)).header("Authorization", seller))
                .andExpect(status().is(missing ? 404 : 400))
                .andExpect(jsonPath("$.code").value(missing ? 4101 : 400));
        assertEquals(missing ? 1 : 0, CALLS.get());
        verify(products, never()).updateStatus(any(), any());
        verifyNoInteractions(skus);
    }

    private static Stream<Arguments> invalidPaths() {
        return Stream.of("on", "off").flatMap(action -> Stream.of("0", "-1", "abc", "1.5",
                "9223372036854775808", Long.toString(Long.MAX_VALUE))
                .map(id -> Arguments.of(action, id, id.equals(Long.toString(Long.MAX_VALUE)))));
    }

    /** 真实上游正常拒绝保留401/403，无法可靠确认身份则503；绝不锁商品或写状态。 */
    @ParameterizedTest
    @MethodSource("identityFailures")
    void failsClosedForRemoteIdentityErrors(String action, int upstreamStatus, String body, int expected) throws Exception {
        REPLY.set(new Reply(upstreamStatus, body));
        Map<String, Object> before = mainRow();
        sql.clear();
        rejected(action, expected, expected);
        assertEquals(1, CALLS.get());
        assertTrue(sql.selects().isEmpty());
        verifyNoInteractions(products, skus);
        assertEquals(before, mainRow());
    }

    private static Stream<Arguments> identityFailures() {
        return Stream.of("on", "off").flatMap(action -> Stream.of(
                Arguments.of(action, 401, "{}", 401),
                Arguments.of(action, 403, "{}", 403),
                Arguments.of(action, 500, "{}", 503),
                Arguments.of(action, 200, "{}", 503),
                Arguments.of(action, 200, "{\"code\":0,\"data\":{\"accountId\":999,\"sellerId\":200}}", 503)));
    }

    /** 之前成功不代表以后一直有效；卖家禁用后本人也不能下架，原ON保持不变。 */
    @Test
    void doesNotCacheIdentityAndRefusesDisabledSellersOffRequest() throws Exception {
        successful("on");
        Map<String, Object> before = mainRow();
        REPLY.set(new Reply(403, "{}"));
        clearInvocations(products, skus);
        rejected("on", 403, 403);
        rejected("off", 403, 403);
        assertEquals(3, CALLS.get());
        assertEquals(before, mainRow());
        verifyNoInteractions(products, skus);
    }

    /** 已ON也完整复检；规则不满足返回明确HTTP错误且原状态/更新时间/规格不变。 */
    @ParameterizedTest
    @ValueSource(strings = {"disabled-category", "missing-category", "missing-required", "disabled-skus", "no-skus"})
    void refusesInvalidRepeatedOnAndPreservesStoredState(String mode) throws Exception {
        jdbc.update("UPDATE product SET status='ON' WHERE id=?", product.getId());
        int code;
        int httpStatus;
        switch (mode) {
            case "disabled-category" -> {
                categories.update(category.getId(), current -> current.setStatus(CommonStatus.DISABLED));
                code = 403;
                httpStatus = 403;
            }
            case "missing-category" -> {
                jdbc.update("DELETE FROM category WHERE id=?", category.getId());
                code = 4001;
                httpStatus = 404;
            }
            case "missing-required" -> {
                templates.save(AttributeTemplateDomainService.create(category, "新增必填", null, false, true));
                code = 4004;
                httpStatus = 400;
            }
            case "disabled-skus" -> {
                jdbc.update("UPDATE sku SET status=0 WHERE product_id=?", product.getId());
                code = 400;
                httpStatus = 400;
            }
            case "no-skus" -> {
                jdbc.update("DELETE FROM sku WHERE product_id=?", product.getId());
                code = 400;
                httpStatus = 400;
            }
            default -> throw new AssertionError(mode);
        }
        Map<String, Object> before = mainRow();
        List<Map<String, Object>> beforeSkus = skuRows();
        rejected("on", httpStatus, code);
        assertEquals(before, mainRow());
        assertEquals(beforeSkus, skuRows());
        verify(products, never()).updateStatus(any(), any());
    }

    /** 草稿可直接下架，类目后来禁用、缺新必填或SKU损坏都不妨碍本人停止销售。 */
    @Test
    void offShelfDoesNotReadBrokenSalePrerequisites() throws Exception {
        categories.update(category.getId(), current -> current.setStatus(CommonStatus.DISABLED));
        templates.save(AttributeTemplateDomainService.create(category, "新增必填", null, false, true));
        jdbc.update("UPDATE sku SET status=2 WHERE product_id=?", product.getId());
        List<Map<String, Object>> beforeSkus = skuRows();
        sql.clear();
        successful("off");
        assertTrue(sql.selects().stream().noneMatch(statement -> statement.contains("from category")
                || statement.contains("from sku") || statement.contains("from attribute_template")));
        verifyNoInteractions(skus);
        assertEquals("OFF", mainRow().get("status"));
        assertEquals(beforeSkus, skuRows());
    }

    /** HTTP路径也经过真实事务代理；已执行UPDATE再失败时返回500且持久状态完整回滚。 */
    @ParameterizedTest
    @ValueSource(strings = {"on", "off"})
    void rollsBackActualUpdateAndReturns500ThroughHttp(String action) throws Exception {
        Map<String, Object> before = mainRow();
        List<Map<String, Object>> beforeSkus = skuRows();
        AtomicInteger completedWrites = new AtomicInteger();
        doAnswer(invocation -> {
            assertTrue(TransactionSynchronizationManager.isActualTransactionActive());
            invocation.callRealMethod();
            completedWrites.incrementAndGet();
            assertEquals(action.equals("on") ? "ON" : "OFF", mainRow().get("status"));
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }).when(products).updateStatus(eq(product.getId()), any(ProductStatus.class));
        rejected(action, 500, 500);
        assertEquals(1, completedWrites.get());
        assertEquals(before, mainRow());
        assertEquals(beforeSkus, skuRows());
    }

    /** 实际OpenAPI展示两个PUT、正整数编号说明、全局Bearer和无请求体，不声称手工Swagger通过。 */
    @Test
    void documentsBothPutRoutesWithoutRequestBodyAndWithBearer() throws Exception {
        String content = mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        JsonNode document = json.readTree(content);
        for (String action : List.of("on", "off")) {
            JsonNode operation = document.path("paths").path("/api/products/{id}/" + action).path("put");
            assertEquals(action.equals("on") ? "上架商品" : "下架商品", operation.path("summary").asText());
            assertEquals("商品接口", operation.path("tags").get(0).asText());
            assertFalse(operation.has("requestBody"));
            JsonNode parameter = operation.path("parameters").get(0);
            assertEquals("id", parameter.path("name").asText());
            assertEquals("path", parameter.path("in").asText());
            assertTrue(parameter.path("required").booleanValue());
            assertEquals("int64", parameter.path("schema").path("format").asText());
            assertTrue(operation.path("responses").has("200"));
        }
        assertTrue(document.path("security").get(0).path("bearerAuth").isArray());
        assertEquals("bearer", document.path("components").path("securitySchemes")
                .path("bearerAuth").path("scheme").asText());
    }

    /** 成功响应必须包含显式null data，状态从真实数据库核对，不只断言空信封。 */
    private void successful(String action) throws Exception {
        String content = mvc.perform(request(action)).andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0)).andReturn().getResponse()
                .getContentAsString(StandardCharsets.UTF_8);
        JsonNode response = json.readTree(content);
        assertTrue(response.has("data"));
        assertTrue(response.path("data").isNull());
        assertEquals("success", response.path("message").asText());
    }

    private void rejected(String action, int httpStatus, int code) throws Exception {
        mvc.perform(request(action)).andExpect(status().is(httpStatus)).andExpect(jsonPath("$.code").value(code));
    }

    private MockHttpServletRequestBuilder request(String action) {
        return put(path(product.getId().toString(), action)).header("Authorization", seller);
    }

    private String path(String id, String action) {
        return "/api/products/" + id + "/" + action;
    }

    private void saveSku(Long price, Integer stock, Integer status) {
        Sku sku = ProductDomainService.createSku(null, price, stock, status);
        sku.setProductId(product.getId());
        skus.save(sku);
    }

    private Map<String, Object> mainRow() {
        return jdbc.queryForMap("SELECT * FROM product WHERE id=?", product.getId());
    }

    private List<Map<String, Object>> skuRows() {
        return jdbc.queryForList("SELECT * FROM sku WHERE product_id=? ORDER BY id", product.getId());
    }

    private void clearDatabase() {
        jdbc.update("DELETE FROM sku");
        jdbc.update("DELETE FROM product");
        jdbc.update("DELETE FROM attribute_template");
        jdbc.update("DELETE FROM category");
    }

    /** 本机用户协议上游，仅响应current GET；真实Feign、Token透传和故障适配保留。 */
    private static HttpServer startUpstream() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.setExecutor(NETWORK);
            server.createContext("/internal/sellers/current", exchange -> {
                CALLS.incrementAndGet();
                AUTHORIZATION.set(exchange.getRequestHeaders().getFirst("Authorization"));
                Reply reply = REPLY.get();
                byte[] body = reply.body().getBytes(StandardCharsets.UTF_8);
                try (exchange) {
                    exchange.getResponseHeaders().set("Content-Type", "application/json");
                    exchange.sendResponseHeaders(reply.status(), body.length);
                    exchange.getResponseBody().write(body);
                }
            });
            server.start();
            return server;
        } catch (IOException exception) {
            throw new IllegalStateException("无法启动上下架HTTP测试的用户协议服务器", exception);
        }
    }

    private record Reply(int status, String body) {
    }
}
