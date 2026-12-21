package com.xingyun.training.product.server;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xingyun.training.product.application.security.CurrentSellerResolver;
import com.xingyun.training.product.application.security.UserContext;
import com.xingyun.training.product.common.model.LoginUser;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.ability.user.SellerIdentity;
import com.xingyun.training.product.domain.aggregate.category.repository.CategoryRepository;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.repository.ProductRepository;
import com.xingyun.training.product.domain.aggregate.product.repository.SkuRepository;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import com.xingyun.training.product.domain.service.CategoryDomainService;
import com.xingyun.training.product.domain.service.ProductDomainService;
import com.xingyun.training.product.domain.service.TokenService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * MockMvc执行真实鉴权、参数绑定、完整应用链及独立H2；不启动8082或请求用户服务。
 * 测试事务仅回滚只读查询夹具，不作为生产快照一致性的证明。
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:w2_product_page_http_test;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE",
        "spring.cloud.nacos.discovery.enabled=false",
        "spring.cloud.nacos.config.enabled=false"
})
@AutoConfigureMockMvc
@Import(ProductPagePersistenceIntegrationTest.SqlCaptureConfiguration.class)
@Transactional
class ProductPageHttpIntegrationTest {
    private static final String PATH = "/api/products/page";
    private static final SellerIdentity SELLER = SellerIdentity.of(10L, 200L);
    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper json;
    @Autowired private TokenService tokens;
    @Autowired private CategoryRepository categories;
    @Autowired private ProductRepository products;
    @Autowired private SkuRepository skus;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private ProductPagePersistenceIntegrationTest.SqlRecorder sql;
    /** 观察真实身份组件未被调用，不能用默认放行的Mock替代它。 */
    @SpyBean private CurrentSellerResolver sellerResolver;
    private Category root;
    private Category child;
    private String buyer;
    private String seller;

    /** 独立数据库内构造父子类目和真实Token，测试不能手工注入登录上下文。 */
    @BeforeEach
    void setUp() {
        assertNull(UserContext.get());
        root = categories.save(CategoryDomainService.create("服装", null, 0));
        child = categories.save(CategoryDomainService.create("上衣", root, 0));
        buyer = "Bearer " + tokens.issue(new LoginUser(90L, 888L, "BUYER", "买家"));
        seller = "Bearer " + tokens.issue(new LoginUser(10L, 999L, "SELLER", "卖家"));
        clearInvocations(sellerResolver);
        sql.clear();
    }

    /** 身份清理由真实拦截器完成；SQL捕获窗口必须在每次测试后移除。 */
    @AfterEach
    void tearDown() {
        try {
            assertNull(UserContext.get());
            verifyNoInteractions(sellerResolver);
        } finally {
            sql.stop();
            UserContext.clear();
        }
    }

    /** 静态/page路由优先于/{id}；买家可读取所有状态，SKU保留禁用和整数极值。 */
    @Test
    void returnsDefaultPageWithAllStatesFullSkusAndThreeSelects() throws Exception {
        Product draft = product("草稿", root, ProductStatus.DRAFT);
        Product on = product("已上架", root, ProductStatus.ON);
        Product off = product("已下架", child, ProductStatus.OFF);
        Sku disabled = sku(off, 0L, 0, 0);
        Sku enabled = sku(off, Long.MAX_VALUE, Integer.MAX_VALUE, 1);
        sku(on, 1L, 1, 1);
        sku(draft, 1L, 1, 1);
        sql.clear();
        JsonNode page = data(request());
        assertEquals(Set.of("list", "total", "page", "size"), fields(page));
        assertEquals(1, page.path("page").intValue());
        assertEquals(10, page.path("size").intValue());
        assertEquals(3, page.path("total").longValue());
        JsonNode list = page.path("list");
        assertEquals(3, list.size());
        assertEquals(off.getId().longValue(), list.get(0).path("id").longValue());
        assertEquals(on.getId().longValue(), list.get(1).path("id").longValue());
        assertEquals(draft.getId().longValue(), list.get(2).path("id").longValue());
        assertEquals(List.of("OFF", "ON", "DRAFT"), List.of(
                list.get(0).path("status").asText(), list.get(1).path("status").asText(),
                list.get(2).path("status").asText()));
        assertEquals(Set.of("id", "name", "categoryId", "status", "attributes", "skus"), fields(list.get(0)));
        JsonNode specs = list.get(0).path("skus");
        assertEquals(2, specs.size());
        assertEquals(Set.of("id", "productId", "spec", "price", "stock", "status"), fields(specs.get(0)));
        assertEquals(disabled.getId().longValue(), specs.get(0).path("id").longValue());
        assertEquals(off.getId().longValue(), specs.get(0).path("productId").longValue());
        assertEquals(0, specs.get(0).path("status").intValue());
        assertEquals(0L, specs.get(0).path("price").longValue());
        assertEquals(0, specs.get(0).path("stock").intValue());
        assertEquals(enabled.getId().longValue(), specs.get(1).path("id").longValue());
        assertEquals(Long.MAX_VALUE, specs.get(1).path("price").longValue());
        assertEquals(Integer.MAX_VALUE, specs.get(1).path("stock").intValue());
        assertEquals(3, sql.selects().size());
        assertEquals(1, sql.selects().stream().filter(s -> s.contains("from sku")).count());
        assertTrue(sql.selects().stream().noneMatch(s -> s.contains(" join ") || s.contains("from category")));
    }

    /** 五字段沿完整HTTP链传播，名称去空格，直接类目不包含子类，状态精确过滤。 */
    @Test
    void combinesFiltersAndReturnsAccuratePartialAndBeyondLastPages() throws Exception {
        product("纯棉A", root, ProductStatus.ON);
        Product latest = product("纯棉B", root, ProductStatus.ON);
        product("纯棉子类", child, ProductStatus.ON);
        product("纯棉草稿", root, ProductStatus.DRAFT);
        product("其他名称", root, ProductStatus.ON);
        JsonNode page = data(request().param("page", "1").param("size", "1")
                .param("keyword", " 纯棉 ").param("status", "ON").param("categoryId", root.getId().toString()));
        assertEquals(2, page.path("total").longValue());
        assertEquals(1, page.path("size").intValue());
        assertEquals(1, page.path("list").size());
        assertEquals(latest.getId().longValue(), page.path("list").get(0).path("id").longValue());
        assertEquals(0, page.path("list").get(0).path("skus").size());
        JsonNode second = data(request().param("page", "2").param("size", "3"));
        assertEquals(5, second.path("total").longValue());
        assertEquals(2, second.path("list").size());
        sql.clear();
        JsonNode beyond = data(request().param("page", Integer.toString(Integer.MAX_VALUE)));
        assertEquals(5, beyond.path("total").longValue());
        assertEquals(Integer.MAX_VALUE, beyond.path("page").intValue());
        assertTrue(beyond.path("list").isEmpty());
        assertTrue(sql.selects().stream().noneMatch(s -> s.contains("from sku")));
    }

    /** SELLER与BUYER都只需有效登录；不存在类目返回200空页且只做count。 */
    @Test
    void allowsSellerAndReturnsEmptyForMissingPositiveCategory() throws Exception {
        product("存在商品", root, ProductStatus.ON);
        sql.clear();
        JsonNode page = data(get(PATH).header("Authorization", seller)
                .param("categoryId", Long.toString(Long.MAX_VALUE)));
        assertEquals(0, page.path("total").longValue());
        assertTrue(page.path("list").isArray());
        assertTrue(page.path("list").isEmpty());
        assertEquals(1, sql.selects().size());
        assertTrue(sql.selects().getFirst().contains("from product"));
    }

    /** 空库与最大合法size、空白关键词均返回正常分页，不制造null集合。 */
    @Test
    void supportsEmptyDatabaseAndMaxSizeWithBlankKeyword() throws Exception {
        JsonNode empty = data(request());
        assertTrue(empty.path("list").isArray());
        assertTrue(empty.path("list").isEmpty());
        Product saved = product("商品", root, ProductStatus.DRAFT);
        JsonNode max = data(request().param("size", "100").param("keyword", "   "));
        assertEquals(100, max.path("size").intValue());
        assertEquals(saved.getId().longValue(), max.path("list").get(0).path("id").longValue());
    }

    /** 类型转换、数值越界和显式空分页参数应统一400，在查库前失败。 */
    @ParameterizedTest
    @CsvSource(value = {
            "page|0", "page|-1", "page|", "page|abc", "page|1.5", "page|2147483648",
            "size|0", "size|-1", "size|101", "size|", "size|abc", "size|1.5", "size|2147483648",
            "categoryId|0", "categoryId|-1", "categoryId|abc", "categoryId|1.5", "categoryId|9223372036854775808",
            "status|INVALID", "status|on", "status|", "status|' ON '"
    }, delimiter = '|', emptyValue = "")
    void rejectsInvalidQueryBeforeAnySelect(String field, String value) throws Exception {
        // CsvSource的未引号空单元格表示null，这里明确转为空字符串模拟?size=。
        mvc.perform(request().param(field, value == null ? "" : value))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(400));
        assertTrue(sql.selects().isEmpty());
    }

    /** 额外覆盖纯空白，防止绑定默认值或trim把非法状态悄悄变成不筛选。 */
    @ParameterizedTest
    @ValueSource(strings = {"page", "size", "status"})
    void rejectsExplicitWhitespace(String field) throws Exception {
        mvc.perform(request().param(field, "   ")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
        assertTrue(sql.selects().isEmpty());
    }

    /** 无Token或无效Token均由真实拦截器拒绝，不能执行查询。 */
    @Test
    void rejectsAnonymousAndInvalidTokenBeforeQuery() throws Exception {
        mvc.perform(get(PATH)).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value(401));
        mvc.perform(get(PATH).header("Authorization", "Bearer invalid"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value(401));
        assertTrue(sql.selects().isEmpty());
    }

    /** 持久化坏值沿完整链返回500，不吞成成功空页或部分列表。 */
    @Test
    void returns500ForCorruptSkuInsteadOfPartialSuccess() throws Exception {
        Product saved = product("坏规格夹具", root, ProductStatus.ON);
        Sku broken = sku(saved, 1L, 1, 1);
        jdbc.update("UPDATE sku SET status=2 WHERE id=?", broken.getId());
        mvc.perform(request()).andExpect(status().isInternalServerError()).andExpect(jsonPath("$.code").value(500));
    }

    /** 实际生成的OpenAPI将五字段列为query参数，无GET body，并包含独立HTTP输出模型。 */
    @Test
    void documentsQueryParametersAndIndependentVoResponse() throws Exception {
        String content = mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        JsonNode document = json.readTree(content);
        JsonNode operation = document.path("paths").path(PATH).path("get");
        assertEquals("分页查询商品", operation.path("summary").asText());
        assertFalse(operation.has("requestBody"));
        Set<String> names = new HashSet<>();
        for (JsonNode parameter : operation.path("parameters")) {
            assertEquals("query", parameter.path("in").asText());
            names.add(parameter.path("name").asText());
        }
        assertEquals(Set.of("page", "size", "keyword", "status", "categoryId"), names);
        assertTrue(document.path("components").path("schemas").has("ProductResponseVO"));
        assertTrue(document.path("components").path("schemas").has("SkuVO"));
        assertTrue(operation.path("responses").path("200").toString().contains("ProductResponseVO"));
    }

    /** 统一读取成功信封，所有请求均经过真实MockMvc过滤与拦截链。 */
    private JsonNode data(MockHttpServletRequestBuilder request) throws Exception {
        String content = mvc.perform(request).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return json.readTree(content).path("data");
    }

    private MockHttpServletRequestBuilder request() {
        return get(PATH).header("Authorization", buyer);
    }

    /** 直接存不同状态仅用于验证读取，不宣称已实现上下架用例。 */
    private Product product(String name, Category category, ProductStatus state) {
        Product product = ProductDomainService.create(name, category, SELLER, null,
                List.of(ProductDomainService.createSku(null, 1L, 1, 1)), List.of());
        product.setStatus(state);
        return products.save(product);
    }

    private Sku sku(Product product, Long price, Integer stock, Integer state) {
        Sku sku = ProductDomainService.createSku("红/M", price, stock, state);
        sku.setProductId(product.getId());
        return skus.save(sku);
    }

    private Set<String> fields(JsonNode node) {
        Set<String> names = new HashSet<>();
        node.fieldNames().forEachRemaining(names::add);
        return names;
    }
}
