package com.xingyun.training.product.server;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.sun.net.httpserver.HttpServer;
import com.xingyun.training.product.application.security.UserContext;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.common.model.LoginUser;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.aggregate.attribute.repository.AttributeTemplateRepository;
import com.xingyun.training.product.domain.aggregate.category.repository.CategoryRepository;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.repository.ProductRepository;
import com.xingyun.training.product.domain.service.AttributeTemplateDomainService;
import com.xingyun.training.product.domain.service.CategoryDomainService;
import com.xingyun.training.product.domain.service.TokenService;
import com.xingyun.training.product.infrastructure.db.repository.SkuRepositoryImpl;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 真实入站 Token、HTTP VO、应用事务、Feign 网络和独立 H2 的端到端验证。
 * 不手工设置登录 ThreadLocal，不使用测试事务；上游为随机本机端口协议服务器，并非真实用户应用。
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:w2_product_http_test;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE",
        "spring.cloud.nacos.discovery.enabled=false",
        "spring.cloud.nacos.config.enabled=false"
})
@AutoConfigureMockMvc
class ProductHttpIntegrationTest {
    private static final String PATH = "/api/products";
    /** 三个编号故意不同，检测把账号/userId误当成卖家归属的错误。 */
    private static final String SUCCESS = "{\"code\":0,\"message\":\"success\",\"data\":{\"accountId\":10,\"sellerId\":200}}";
    private static final AtomicReference<Reply> REPLY = new AtomicReference<>(new Reply(200, SUCCESS));
    private static final AtomicInteger CALLS = new AtomicInteger();
    private static final AtomicReference<String> AUTHORIZATION = new AtomicReference<>();
    private static final AtomicReference<String> TARGET = new AtomicReference<>();
    private static final ExecutorService EXECUTOR = Executors.newCachedThreadPool();
    private static final HttpServer UPSTREAM = startUpstream();

    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper json;
    @Autowired private TokenService tokens;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private CategoryRepository categories;
    @Autowired private AttributeTemplateRepository templates;
    @Autowired private ProductRepository products;
    /** 默认真实仓储；仅回滚测试在第二次真实插入后注入异常。 */
    @SpyBean private SkuRepositoryImpl skuRepository;
    private Category child;
    private Category freeCategory;
    private String seller;
    private String buyer;

    /** 仅替换用户能力的目标 URL，不替换 Feign、能力适配、TokenInterceptor 或本地数据库。 */
    @DynamicPropertySource
    static void upstreamUrl(DynamicPropertyRegistry registry) {
        registry.add("app.user-service.url", () -> "http://127.0.0.1:" + UPSTREAM.getAddress().getPort());
    }

    /** 准备数据在生产用例事务外提交，避免测试回滚掩盖真实业务提交问题。 */
    @BeforeEach
    void setUp() {
        UserContext.clear();
        clearDatabase();
        CALLS.set(0);
        AUTHORIZATION.set(null);
        TARGET.set(null);
        REPLY.set(new Reply(200, SUCCESS));
        Category parent = categories.save(CategoryDomainService.create("服装", null, 0));
        child = categories.save(CategoryDomainService.create("T恤", parent, 0));
        freeCategory = categories.save(CategoryDomainService.create("无模板类目", null, 0));
        templates.save(AttributeTemplateDomainService.create(parent, "父类必填不继承", null, false, true));
        templates.save(AttributeTemplateDomainService.create(child, "面料", null, false, true));
        seller = "Bearer " + tokens.issue(new LoginUser(10L, 999L, "SELLER", "卖家"));
        buyer = "Bearer " + tokens.issue(new LoginUser(90L, 888L, "BUYER", "买家"));
        assertFalse(TransactionSynchronizationManager.isActualTransactionActive());
    }

    /** 断言由拦截器清理身份，而不是测试先清掉再假装没有泄漏。 */
    @AfterEach
    void tearDown() {
        try {
            assertNull(UserContext.get());
        } finally {
            UserContext.clear();
            clearDatabase();
        }
    }

    @AfterAll
    static void stopUpstream() {
        UPSTREAM.stop(0);
        EXECUTOR.shutdownNow();
    }

    /** 完整请求经真实鉴权提交，默认、规范化、真实归属和六字段契约同时成立。 */
    @Test
    void publishesDraftWithRealSellerAndAllSkusThenBuyerReadsExactJson() throws Exception {
        ObjectNode request = request();
        // 未知字段沿用已有 Jackson 行为，不新增拒绝规则；但绝不能影响真实归属和商品状态。
        request.put("sellerId", 777);
        request.put("status", "ON");
        JsonNode created = published(request);
        long id = created.path("id").longValue();
        assertEquals("纯棉T恤", created.path("name").textValue());
        assertEquals("DRAFT", created.path("status").textValue());
        assertEquals(child.getId().longValue(), created.path("categoryId").longValue());
        assertEquals(Set.of("id", "name", "categoryId", "status", "attributes", "skus"), fields(created));
        assertEquals("棉", created.path("attributes").path("面料").textValue());
        assertEquals("允许", created.path("attributes").path("额外属性").textValue());
        assertEquals(2, created.path("skus").size());
        JsonNode enabled = created.path("skus").get(0);
        JsonNode disabled = created.path("skus").get(1);
        assertEquals(Set.of("id", "productId", "spec", "price", "stock", "status"), fields(enabled));
        assertTrue(enabled.path("id").longValue() > 0);
        assertEquals(id, enabled.path("productId").longValue());
        assertEquals(" 红色/M ", enabled.path("spec").textValue());
        assertEquals(9900L, enabled.path("price").longValue());
        assertEquals(1, enabled.path("stock").intValue());
        assertEquals(1, enabled.path("status").intValue());
        assertTrue(disabled.path("spec").isNull());
        assertEquals(id, disabled.path("productId").longValue());
        assertEquals(0, disabled.path("status").intValue());
        assertEquals(0L, disabled.path("price").longValue());
        assertEquals(0, disabled.path("stock").intValue());
        assertEquals(200L, jdbc.queryForObject("SELECT seller_id FROM product WHERE id=?", Long.class, id));
        assertEquals("DRAFT", jdbc.queryForObject("SELECT status FROM product WHERE id=?", String.class, id));
        assertEquals(1, count("product"));
        assertEquals(2, count("sku"));
        assertEquals(seller, AUTHORIZATION.get());
        assertEquals("GET /internal/sellers/current", TARGET.get());
        assertEquals(created, detail(id, buyer));
        assertEquals(1, CALLS.get());
    }

    /** 缺省与显式 null 的可选字段等价，空属性以对象返回，SKU状态默认启用。 */
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void defaultsOptionalFieldsWithoutRequiredTemplates(boolean explicitNull) throws Exception {
        ObjectNode request = request();
        request.put("categoryId", freeCategory.getId());
        // 启用规格本身也允许零价/零库存，不仅是禁用规格可取零值。
        sku(request).put("price", 0).put("stock", 0);
        if (explicitNull) {
            request.putNull("attributes");
            sku(request).putNull("spec").putNull("status");
        } else {
            request.remove("attributes");
            sku(request).remove("spec");
        }
        JsonNode created = published(request);
        assertTrue(created.path("attributes").isObject());
        assertEquals(0, created.path("attributes").size());
        assertEquals(1, created.path("skus").get(0).path("status").intValue());
        assertEquals(0L, created.path("skus").get(0).path("price").longValue());
        assertEquals(0, created.path("skus").get(0).path("stock").intValue());
        assertTrue(created.path("skus").get(0).path("spec").isNull());
        assertEquals("{}", jdbc.queryForObject("SELECT attributes FROM product WHERE id=?", String.class,
                created.path("id").longValue()));
    }

    /** 名称按trim后边界、金额和库存按最大整数精确往返，不发生浮点精度损失。 */
    @Test
    void acceptsTrimmedMaxNameAndExactIntegerLimits() throws Exception {
        ObjectNode request = request();
        request.put("name", " " + "名".repeat(128) + " ");
        sku(request).put("price", Long.MAX_VALUE).put("stock", Integer.MAX_VALUE).put("spec", "规".repeat(128));
        JsonNode created = published(request);
        assertEquals("名".repeat(128), created.path("name").textValue());
        assertEquals(Long.MAX_VALUE, created.path("skus").get(0).path("price").longValue());
        assertEquals(Integer.MAX_VALUE, created.path("skus").get(0).path("stock").intValue());
        assertEquals(created, detail(created.path("id").longValue(), buyer));
    }

    /** 未登录/无效Token在入站拦截器终止，两条路由都不访问上游或数据库。 */
    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"Bearer invalid-token", "Basic abc", "Bearer "})
    void rejectsMissingOrInvalidToken(String authorization) throws Exception {
        var create = post(PATH).contentType(MediaType.APPLICATION_JSON).content(request().toString());
        var read = get(PATH + "/1");
        if (authorization != null) {
            create.header("Authorization", authorization);
            read.header("Authorization", authorization);
        }
        mvc.perform(create).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value(401));
        mvc.perform(read).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value(401));
        assertNoWrites();
        assertEquals(0, CALLS.get());
    }

    /** 有合法Token也不代表能发布，买家不能绕过应用写权限。 */
    @Test
    void rejectsBuyerPublishBeforeRemoteLookup() throws Exception {
        postBody(request().toString(), buyer).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));
        assertNoWrites();
        assertEquals(0, CALLS.get());
    }

    /** HTTP反序列化、Bean Validation与领域校验各自拦截坏值，不进行远程查询或写库。 */
    @ParameterizedTest(name = "{0} = {1}")
    @MethodSource("invalidInputs")
    void rejectsInvalidInputBeforeRemoteCall(String field, String value) throws Exception {
        ObjectNode request = request();
        JsonNode parsed = json.readTree(value);
        if (field.startsWith("sku.")) {
            sku(request).set(field.substring(4), parsed);
        } else {
            request.set(field, parsed);
        }
        rejected(request.toString(), 400, 400);
        assertEquals(0, CALLS.get());
    }

    /** 同类边界合并参数化测试，避免为每个null/空白复制整段测试流程。 */
    private static Stream<Arguments> invalidInputs() {
        return Stream.of(
                Arguments.of("name", "null"), Arguments.of("name", "\"\""), Arguments.of("name", "\"   \""),
                Arguments.of("name", "\"" + "名".repeat(129) + "\""),
                Arguments.of("categoryId", "null"), Arguments.of("categoryId", "0"), Arguments.of("categoryId", "-1"),
                Arguments.of("categoryId", "1.5"), Arguments.of("categoryId", "9223372036854775808"),
                Arguments.of("attributes", "[]"), Arguments.of("attributes", "{\"面料\":{}}"),
                Arguments.of("skus", "null"), Arguments.of("skus", "[]"), Arguments.of("skus", "[null]"),
                Arguments.of("skus", "{}"),
                Arguments.of("sku.price", "null"), Arguments.of("sku.price", "-1"),
                Arguments.of("sku.price", "1.5"), Arguments.of("sku.price", "9223372036854775808"),
                Arguments.of("sku.stock", "null"), Arguments.of("sku.stock", "-1"),
                Arguments.of("sku.stock", "1.5"), Arguments.of("sku.stock", "2147483648"),
                Arguments.of("sku.status", "-1"), Arguments.of("sku.status", "2"), Arguments.of("sku.status", "1.5"),
                Arguments.of("sku.spec", "{}"), Arguments.of("sku.spec", "\"" + "规".repeat(129) + "\""));
    }

    /** 缺少必传字段与字段显式null都须拒绝，包括嵌套规格中的必传数据。 */
    @ParameterizedTest
    @ValueSource(strings = {"name", "categoryId", "skus", "sku.price", "sku.stock"})
    void rejectsMissingRequiredField(String field) throws Exception {
        ObjectNode request = request();
        if (field.startsWith("sku.")) {
            sku(request).remove(field.substring(4));
        } else {
            request.remove(field);
        }
        rejected(request.toString(), 400, 400);
        assertEquals(0, CALLS.get());
    }

    /** 即使规格被禁用也不能隐藏坏价格/库存；全部禁用也不能发布。 */
    @ParameterizedTest
    @ValueSource(strings = {"price", "stock", "allDisabled"})
    void rejectsInvalidDisabledSkuOrNoEnabledSku(String field) throws Exception {
        ObjectNode request = request();
        if (field.equals("allDisabled")) {
            sku(request).put("status", 0);
        } else {
            ((ObjectNode) request.path("skus").get(1)).put(field, -1);
        }
        rejected(request.toString(), 400, 400);
        // 单条坏规格在远程前拒绝；“至少一个启用”由加载类目后的聚合规则判断。
        assertEquals(field.equals("allDisabled") ? 1 : 0, CALLS.get());
    }

    /** 错误JSON/错误根类型/空请求体统一400，不泄漏底层反序列化异常。 */
    @ParameterizedTest
    @ValueSource(strings = {"", "{", "[]", "null", "\"商品\""})
    void rejectsMalformedBody(String body) throws Exception {
        rejected(body, 400, 400);
        assertEquals(0, CALLS.get());
    }

    /** 远程身份失败关闭：401/403保持语义，依赖故障或坏协议503，无任何部分写入。 */
    @ParameterizedTest
    @MethodSource("upstreamFailures")
    void rejectsRemoteFailureWithoutWritingOrRetry(int upstreamStatus, String body, int expected) throws Exception {
        REPLY.set(new Reply(upstreamStatus, body));
        postBody(request().toString(), seller).andExpect(status().is(expected))
                .andExpect(jsonPath("$.code").value(expected));
        assertNoWrites();
        assertEquals(1, CALLS.get());
        assertEquals(seller, AUTHORIZATION.get());
    }

    private static Stream<Arguments> upstreamFailures() {
        return Stream.of(
                Arguments.of(401, "{}", 401), Arguments.of(403, "{}", 403),
                Arguments.of(500, "{}", 503), Arguments.of(503, "{}", 503),
                Arguments.of(200, "not-json", 503), Arguments.of(200, "{}", 503),
                Arguments.of(200, "{\"code\":0,\"data\":{\"accountId\":20,\"sellerId\":200}}", 503),
                Arguments.of(200, "{\"code\":0,\"data\":{\"accountId\":10,\"sellerId\":\"200\"}}", 503));
    }

    /** 查类目/直接模板后的业务失败沿用既有错误码，准备数据不随失败消失。 */
    @ParameterizedTest
    @ValueSource(strings = {"missingCategory", "disabledCategory", "missingAttribute", "nullAttribute", "blankAttribute"})
    void rejectsCategoryOrRequiredAttributeFailure(String reason) throws Exception {
        ObjectNode request = request();
        int http = 400;
        int code = 4004;
        switch (reason) {
            case "missingCategory" -> { request.put("categoryId", Long.MAX_VALUE); http = 404; code = 4001; }
            case "disabledCategory" -> {
                categories.update(child.getId(), current -> current.setStatus(CommonStatus.DISABLED));
                http = 403;
                code = 403;
            }
            case "missingAttribute" -> ((ObjectNode) request.path("attributes")).remove("面料");
            case "nullAttribute" -> ((ObjectNode) request.path("attributes")).putNull("面料");
            case "blankAttribute" -> ((ObjectNode) request.path("attributes")).put("面料", "  ");
            default -> throw new AssertionError(reason);
        }
        rejected(request.toString(), http, code);
        assertEquals(1, CALLS.get());
        assertEquals(3, count("category"));
        assertEquals(2, count("attribute_template"));
    }

    /** 从HTTP经过真实Cmd事务，第二条INSERT后注入异常，HTTP500且所有商品数据回滚。 */
    @Test
    void rollsBackAllRowsAfterSecondRealSkuInsertFailsThroughHttp() throws Exception {
        AtomicInteger writes = new AtomicInteger();
        AtomicBoolean sawRowsInTransaction = new AtomicBoolean();
        doAnswer(invocation -> {
            assertTrue(TransactionSynchronizationManager.isActualTransactionActive());
            Object result = invocation.callRealMethod();
            if (writes.incrementAndGet() == 2) {
                sawRowsInTransaction.set(count("product") == 1 && count("sku") == 2);
                throw new BizException(ErrorCode.INTERNAL_ERROR);
            }
            return result;
        }).when(skuRepository).save(any(Sku.class));
        rejected(request().toString(), 500, 500);
        assertEquals(2, writes.get());
        assertTrue(sawRowsInTransaction.get());
        assertFalse(TransactionSynchronizationManager.isActualTransactionActive());
        assertEquals(3, count("category"));
        assertEquals(2, count("attribute_template"));
    }

    /** 详情保留所有状态和规格，类目停用/新增模板/依赖不可用均不重跑发布校验。 */
    @ParameterizedTest
    @EnumSource(ProductStatus.class)
    void buyerReadsAllStatesWithoutRecheckingPublication(ProductStatus state) throws Exception {
        JsonNode created = published(request());
        long id = created.path("id").longValue();
        // 仓储改状态只是测试准备，不代表上下架用例已实现。
        products.updateStatus(id, state);
        categories.update(child.getId(), current -> current.setStatus(CommonStatus.DISABLED));
        templates.save(AttributeTemplateDomainService.create(child, "发布后新增必填", null, false, true));
        REPLY.set(new Reply(503, "{}"));
        ((ObjectNode) created).put("status", state.name());
        assertEquals(created, detail(id, buyer));
        assertEquals(created, detail(id, seller));
        assertEquals(1, CALLS.get());
    }

    /** 缺失商品404/4101；非法路径和非正数400，均不访问远程服务。 */
    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "abc", "1.5", "9223372036854775808", "9223372036854775807"})
    void rejectsMissingOrInvalidDetailId(String id) throws Exception {
        boolean missing = id.equals("9223372036854775807");
        mvc.perform(get(PATH + "/" + id).header("Authorization", buyer))
                .andExpect(status().is(missing ? 404 : 400))
                .andExpect(jsonPath("$.code").value(missing ? 4101 : 400));
        assertEquals(0, CALLS.get());
        assertNoWrites();
    }

    /** 读取实际OpenAPI文档验证路由、中文Tag、独立VO和Bearer，不冒充手工Swagger验收。 */
    @Test
    void documentsBothRoutesWithIndependentVoAndBearer() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/products'].post.summary").value("发布商品"))
                .andExpect(jsonPath("$.paths['/api/products'].post.tags[0]").value("商品接口"))
                .andExpect(jsonPath("$.paths['/api/products/{id}'].get.summary").value("查询商品详情"))
                .andExpect(jsonPath("$.paths['/api/products'].post.requestBody.content['application/json'].schema['$ref']")
                        .value("#/components/schemas/ProductCreateRequestVO"))
                .andExpect(jsonPath("$.components.schemas.ProductCreateRequestVO.properties.skus.items['$ref']")
                        .value("#/components/schemas/SkuRequestVO"))
                .andExpect(jsonPath("$.components.schemas.ProductResponseVO.properties.skus.items['$ref']")
                        .value("#/components/schemas/SkuVO"))
                .andExpect(jsonPath("$.components.schemas.SkuVO.properties.price.format").value("int64"))
                .andExpect(jsonPath("$.security[0].bearerAuth").isArray())
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"));
    }

    /** 默认合法请求有一启用（状态缺省）和一禁用，不填写父类目必填项。 */
    private ObjectNode request() {
        ObjectNode request = json.createObjectNode();
        request.put("name", " 纯棉T恤 ").put("categoryId", child.getId());
        request.putObject("attributes").put("面料", "棉").put("额外属性", "允许");
        var skus = request.putArray("skus");
        skus.addObject().put("spec", " 红色/M ").put("price", 9900).put("stock", 1);
        skus.addObject().putNull("spec").put("price", 0).put("stock", 0).put("status", 0);
        return request;
    }

    private ObjectNode sku(ObjectNode request) {
        return (ObjectNode) request.path("skus").get(0);
    }

    /** 只通过真实HTTP创建，明确断言成功信封后再读取data。 */
    private JsonNode published(ObjectNode request) throws Exception {
        String body = postBody(request.toString(), seller).andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0)).andExpect(jsonPath("$.message").value("success"))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertNull(UserContext.get());
        return json.readTree(body).path("data");
    }

    private JsonNode detail(long id, String token) throws Exception {
        String body = mvc.perform(get(PATH + "/" + id).header("Authorization", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertNull(UserContext.get());
        return json.readTree(body).path("data");
    }

    private ResultActions postBody(String body, String token) throws Exception {
        return mvc.perform(post(PATH).header("Authorization", token).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private void rejected(String body, int http, int code) throws Exception {
        postBody(body, seller).andExpect(status().is(http)).andExpect(jsonPath("$.code").value(code));
        assertNoWrites();
        assertNull(UserContext.get());
    }

    private void assertNoWrites() {
        assertEquals(0, count("product"));
        assertEquals(0, count("sku"));
    }

    /** table仅由本类固定字面量传入，不从HTTP请求拼接SQL。 */
    private int count(String table) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class);
    }

    private Set<String> fields(JsonNode node) {
        Set<String> names = new HashSet<>();
        node.fieldNames().forEachRemaining(names::add);
        return names;
    }

    /** 仅操作本类专用内存库，不访问运行服务的数据库。 */
    private void clearDatabase() {
        jdbc.update("DELETE FROM sku");
        jdbc.update("DELETE FROM product");
        jdbc.update("DELETE FROM attribute_template");
        jdbc.update("DELETE FROM category");
    }

    /** 使用真实网络响应来驱动已实现的用户能力适配，不模拟一个永远有效的sellerId。 */
    private static HttpServer startUpstream() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.setExecutor(EXECUTOR);
            server.createContext("/", exchange -> {
                CALLS.incrementAndGet();
                AUTHORIZATION.set(exchange.getRequestHeaders().getFirst("Authorization"));
                TARGET.set(exchange.getRequestMethod() + " " + exchange.getRequestURI());
                Reply reply = REPLY.get();
                byte[] body = reply.body().getBytes(StandardCharsets.UTF_8);
                try (exchange) {
                    exchange.getResponseHeaders().set("Content-Type", "application/json;charset=UTF-8");
                    exchange.sendResponseHeaders(reply.status(), body.length);
                    exchange.getResponseBody().write(body);
                }
            });
            server.start();
            return server;
        } catch (IOException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    /** 每次请求读取一个不可变响应计划，测试之间不泄漏状态。 */
    private record Reply(int status, String body) { }
}
