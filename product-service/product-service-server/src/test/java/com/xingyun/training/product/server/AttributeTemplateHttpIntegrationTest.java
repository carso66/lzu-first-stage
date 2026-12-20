package com.xingyun.training.product.server;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xingyun.training.product.application.security.UserContext;
import com.xingyun.training.product.domain.aggregate.attribute.repository.AttributeTemplateRepository;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import com.xingyun.training.product.domain.aggregate.category.repository.CategoryRepository;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.common.model.LoginUser;
import com.xingyun.training.product.domain.service.AttributeTemplateDomainService;
import com.xingyun.training.product.domain.service.CategoryDomainService;
import com.xingyun.training.product.domain.service.TokenService;
import com.xingyun.training.product.infrastructure.db.repository.AttributeTemplateRepositoryImpl;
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
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.doReturn;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * 真实 Token、MockMvc 请求链、转换器、应用用例与 H2 的端到端验证。
 * 测试事务仅隔离数据；业务事务提交/回滚证据沿用 AttributeTemplateApplicationIntegrationTest。
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:attribute_template_http_test;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE",
        "spring.cloud.nacos.discovery.enabled=false"
})
@AutoConfigureMockMvc
@Transactional
class AttributeTemplateHttpIntegrationTest {
    private static final String PATH = "/api/attribute-templates";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper json;
    @Autowired
    private TokenService tokenService;
    @Autowired
    private CategoryRepository categoryRepository;
    @Autowired
    private AttributeTemplateRepository templateRepository;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    /** 默认执行真实实现，仅在唯一索引兜底测试中模拟预检查漏看竞争写入。 */
    @SpyBean
    private AttributeTemplateRepositoryImpl repositorySpy;

    private Category clothing;
    private Category digital;
    private String sellerToken;
    private String buyerToken;

    /** 使用数据库实际编号准备夹具，Token 使用已有实现签发，不 Mock 鉴权结果。 */
    @BeforeEach
    void setUp() {
        UserContext.clear();
        clothing = categoryRepository.save(CategoryDomainService.create("服装", null, 0));
        digital = categoryRepository.save(CategoryDomainService.create("数码", null, 0));
        sellerToken = tokenFor("SELLER");
        buyerToken = tokenFor("BUYER");
    }

    /** 不让 MockMvc 同线程中的身份泄漏给其他用例。 */
    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    /** 最小输入经过完整 HTTP 链，名称去空格，默认值同时反映在响应和数据库。 */
    @Test
    void createsWithDefaultsAndTrimsName() throws Exception {
        long id = create(clothing.getId(), " 颜色 ");
        AttributeTemplate saved = templateRepository.findById(id).orElseThrow();
        assertEquals("颜色", saved.getName());
        assertEquals(clothing.getId(), saved.getCategoryId());
        assertTrue(saved.getOptions().isEmpty());
        assertFalse(saved.getSkuDimension());
        assertFalse(saved.getRequired());
        assertNotNull(saved.getCreatedAt());
        assertEquals(saved.getCreatedAt(), saved.getUpdatedAt());
        assertEquals(0, saved.getVersion());
        assertNull(UserContext.get());
    }

    /** 显式 null 与省略语义相同，入口转换不能填错默认值。 */
    @Test
    void acceptsExplicitNullOptionalFields() throws Exception {
        postBody("{\"categoryId\":" + clothing.getId()
                + ",\"name\":\"面料\",\"options\":null,\"skuDimension\":null,\"required\":null}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.options").isEmpty())
                .andExpect(jsonPath("$.data.skuDimension").value(false))
                .andExpect(jsonPath("$.data.required").value(false));
        assertTrue(templateRepository.listByCategoryId(clothing.getId()).getFirst().getOptions().isEmpty());
        assertNull(UserContext.get());
    }

    /** 两个标记的四种组合独立传递，防止 false 在转换时丢失或被另一个标记推导。 */
    @ParameterizedTest
    @CsvSource({"true,true", "true,false", "false,true", "false,false"})
    void preservesIndependentFlags(boolean sku, boolean required) throws Exception {
        String body = json.writeValueAsString(Map.of("categoryId", clothing.getId(), "name", "颜色",
                "skuDimension", sku, "required", required, "options", List.of("红", "蓝")));
        String result = postBody(body).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.skuDimension").value(sku))
                .andExpect(jsonPath("$.data.required").value(required))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        AttributeTemplate saved = templateRepository.findById(json.readTree(result).path("data").path("id").longValue())
                .orElseThrow();
        assertEquals(sku, saved.getSkuDimension());
        assertEquals(required, saved.getRequired());
        assertEquals(List.of("红", "蓝"), saved.getOptions());
    }

    /** 标准 JSON 在 HTTP 和数据库往返中保留特殊字符串、顺序、空白、重复和 null 成员。 */
    @Test
    void roundTripsSpecialOptionsThroughCreateAndList() throws Exception {
        List<String> options = Arrays.asList("中文", "a\"b", "c\\d", "换\n行", "", "  ", null, "中文");
        String body = json.writeValueAsString(Map.of("categoryId", clothing.getId(), "name", "特殊选项", "options", options));
        String response = postBody(body).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.options", hasSize(8))).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        // JSON 响应按 UTF-8 解码，不能用 MockHttpServletResponse 的默认文本编码误判中文乱码。
        JsonNode expected = json.valueToTree(options);
        assertEquals(expected, json.readTree(response).path("data").path("options"));
        String listed = getList(buyerToken, clothing.getId().toString())
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertEquals(expected, json.readTree(listed).path("data").get(0).path("options"));
        assertEquals(options, templateRepository.listByCategoryId(clothing.getId()).getFirst().getOptions());
    }

    /** 禁用类目只影响后续商品等业务，此处按已确认规则仍允许挂模板。 */
    @Test
    void createsUnderDisabledCategory() throws Exception {
        categoryRepository.update(clothing.getId(), category -> category.setStatus(CommonStatus.DISABLED));
        long id = create(clothing.getId(), "颜色");
        assertEquals(clothing.getId(), templateRepository.findById(id).orElseThrow().getCategoryId());
        assertEquals(CommonStatus.DISABLED, categoryRepository.findById(clothing.getId()).orElseThrow().getStatus());
    }

    /** 先 trim 再判断长度，原始字符串含额外首尾空格不应误拒绝合法 64 字符。 */
    @Test
    void acceptsTrimmed64CharacterName() throws Exception {
        String name = "名".repeat(64);
        long id = create(clothing.getId(), " " + name + " ");
        assertEquals(name, templateRepository.findById(id).orElseThrow().getName());
    }

    /** 去空格后超过 64 字符拒绝且已有模板完整不变。 */
    @Test
    void rejects65CharacterName() throws Exception {
        assertRejected(json.writeValueAsString(Map.of("categoryId", clothing.getId(), "name", "名".repeat(65))), 400, 400);
    }

    /** 同类目规范化重名为 409，其他类目的同名模板允许创建。 */
    @Test
    void rejectsDuplicateInSameCategoryButAllowsOtherCategory() throws Exception {
        long first = create(clothing.getId(), "颜色");
        List<AttributeTemplate> before = snapshot();
        postBody(json.writeValueAsString(Map.of("categoryId", clothing.getId(), "name", " 颜色 ")))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value(409))
                .andExpect(jsonPath("$.data").value(nullValue()));
        assertEquals(before, snapshot());
        long second = create(digital.getId(), "颜色");
        assertNotEquals(first, second);
        assertEquals(2, snapshot().size());
    }

    /** 仅让应用预检查漏看已存在记录，真实数据库重复键仍由全局处理器安全转成 HTTP 409。 */
    @Test
    void mapsDatabaseDuplicateKeyToConflict() throws Exception {
        create(clothing.getId(), "颜色");
        List<AttributeTemplate> before = snapshot();
        doReturn(false).when(repositorySpy).existsByCategoryIdAndName(clothing.getId(), "颜色");
        postBody(json.writeValueAsString(Map.of("categoryId", clothing.getId(), "name", "颜色")))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value(409))
                .andExpect(jsonPath("$.message").value("数据已存在"))
                .andExpect(jsonPath("$.data").value(nullValue()));
        assertEquals(before, snapshot());
        assertNull(UserContext.get());
    }

    /** 不存在的正整数类目返回 404 / 4001，而不是自动创建类目或保存孤立模板。 */
    @Test
    void rejectsMissingCategory() throws Exception {
        assertRejected(json.writeValueAsString(Map.of("categoryId", Long.MAX_VALUE, "name", "颜色")), 404, 4001);
    }

    /** 已登录买家不能写模板，合法输入也必须拒绝；保存前后原记录完全一致。 */
    @Test
    void rejectsBuyerWrite() throws Exception {
        seedTemplate();
        List<AttributeTemplate> before = snapshot();
        mockMvc.perform(post(PATH).header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("categoryId", clothing.getId(), "name", "买家不应创建"))))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(403))
                .andExpect(jsonPath("$.data").value(nullValue()));
        assertEquals(before, snapshot());
        assertNull(UserContext.get());
    }

    /** 新增和列表都沿用统一 Token 拦截器：缺失或无效凭证均为 401。 */
    @ParameterizedTest
    @ValueSource(strings = {"missing", "invalid"})
    void requiresLoginForBothEndpoints(String kind) throws Exception {
        seedTemplate();
        List<AttributeTemplate> before = snapshot();
        var write = post(PATH).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("categoryId", clothing.getId(), "name", "颜色")));
        var read = get(PATH);
        if (kind.equals("invalid")) {
            write.header("Authorization", "Bearer invalid-token");
            read.header("Authorization", "Bearer invalid-token");
        }
        mockMvc.perform(write).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value(401));
        mockMvc.perform(read).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value(401));
        assertEquals(before, snapshot());
        assertNull(UserContext.get());
    }

    /** 创建缺失字段、非法编号/类型、错误 JSON、缺体等均为 400，不能静默截断 JSON 小数编号。 */
    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"name\":\"颜色\"}", "{\"categoryId\":null,\"name\":\"颜色\"}",
            "{\"categoryId\":0,\"name\":\"颜色\"}", "{\"categoryId\":-1,\"name\":\"颜色\"}",
            "{\"categoryId\":$ID}", "{\"categoryId\":$ID,\"name\":null}",
            "{\"categoryId\":$ID,\"name\":\"\"}", "{\"categoryId\":$ID,\"name\":\"   \"}",
            "{\"categoryId\":1.5,\"name\":\"颜色\"}", "{\"categoryId\":\"abc\",\"name\":\"颜色\"}",
            "{\"categoryId\":true,\"name\":\"颜色\"}", "{\"categoryId\":9223372036854775808,\"name\":\"颜色\"}",
            "{\"categoryId\":$ID,\"name\":{}}", "{\"categoryId\":$ID,\"name\":\"颜色\",\"options\":{}}",
            "{\"categoryId\":$ID,\"name\":\"颜色\",\"options\":[{}]}",
            "{\"categoryId\":$ID,\"name\":\"颜色\",\"skuDimension\":[]}",
            "{\"categoryId\":$ID,\"name\":\"颜色\",\"required\":{}}", "{", "[]", "null", ""})
    void rejectsInvalidCreateBody(String raw) throws Exception {
        assertRejected(raw.replace("$ID", clothing.getId().toString()), 400, 400);
    }

    /** 全部和精确筛选都按 id 升序返回，买家、卖家均可读取。 */
    @Test
    void listsAllAndFilteredTemplatesInIdOrder() throws Exception {
        long first = create(clothing.getId(), "颜色");
        long second = create(digital.getId(), "功率");
        long third = create(clothing.getId(), "尺码");
        getList(buyerToken, null).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data", hasSize(3)))
                .andExpect(jsonPath("$.data[0].id").value(first))
                .andExpect(jsonPath("$.data[1].id").value(second))
                .andExpect(jsonPath("$.data[2].id").value(third));
        getList(sellerToken, clothing.getId().toString()).andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(2)))
                .andExpect(jsonPath("$.data[0].id").value(first))
                .andExpect(jsonPath("$.data[1].id").value(third));
        getList(buyerToken, digital.getId().toString()).andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(1)))
                .andExpect(jsonPath("$.data[0].categoryId").value(digital.getId()));
        assertNull(UserContext.get());
    }

    /** 没有模板、存在但无模板的类目、不存在的正整数类目都正常返回 []。 */
    @Test
    void returnsEmptyArraysForNoMatches() throws Exception {
        getList(buyerToken, null).andExpect(status().isOk()).andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data").isEmpty());
        create(clothing.getId(), "颜色");
        for (Long categoryId : List.of(digital.getId(), Long.MAX_VALUE)) {
            getList(buyerToken, categoryId.toString()).andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(0)).andExpect(jsonPath("$.data").isArray())
                    .andExpect(jsonPath("$.data").isEmpty());
        }
    }

    /** 筛选编号必须为正整数文本，非法条件统一返回 400，不意外退化为查全部。 */
    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "abc", "1.5", "9223372036854775808"})
    void rejectsInvalidCategoryFilter(String categoryId) throws Exception {
        seedTemplate();
        List<AttributeTemplate> before = snapshot();
        getList(buyerToken, categoryId).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400)).andExpect(jsonPath("$.data").value(nullValue()));
        assertEquals(before, snapshot());
        assertNull(UserContext.get());
    }

    /** SQL NULL 读取兼容值经过响应转换仍为 []、false，而不是 HTTP null。 */
    @Test
    void listsSqlNullColumnsWithConfirmedDefaults() throws Exception {
        AttributeTemplate seeded = seedTemplate();
        jdbcTemplate.update("UPDATE attribute_template SET options=NULL, sku_dimension=NULL, required_flag=NULL WHERE id=?",
                seeded.getId());
        getList(buyerToken, clothing.getId().toString()).andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].options").isEmpty())
                .andExpect(jsonPath("$.data[0].skuDimension").value(false))
                .andExpect(jsonPath("$.data[0].required").value(false));
    }

    /** 损坏存储数据通过 HTTP 返回明确 500，不伪装为 400 或空结果。 */
    @Test
    void reportsCorruptStoredJsonAsServerError() throws Exception {
        AttributeTemplate seeded = seedTemplate();
        jdbcTemplate.update("UPDATE attribute_template SET options=? WHERE id=?", "secret-invalid-json", seeded.getId());
        getList(buyerToken, clothing.getId().toString()).andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value(500))
                .andExpect(jsonPath("$.message").value("属性模板可选值持久化数据异常"))
                .andExpect(jsonPath("$.data").value(nullValue()));
        assertEquals("secret-invalid-json", jdbcTemplate.queryForObject(
                "SELECT options FROM attribute_template WHERE id=?", String.class, seeded.getId()));
        assertNull(UserContext.get());
    }

    /** 检查实际生成的 OpenAPI：中文分组、双路由、HTTP VO、字段类型和 Bearer 配置。 */
    @Test
    void exposesBothEndpointsWithHttpVoSchemasInOpenApi() throws Exception {
        mockMvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/attribute-templates'].post.summary").value("新增属性模板"))
                .andExpect(jsonPath("$.paths['/api/attribute-templates'].post.tags[0]").value("属性模板接口"))
                .andExpect(jsonPath("$.paths['/api/attribute-templates'].get.summary").value("查询属性模板列表"))
                .andExpect(jsonPath("$.paths['/api/attribute-templates'].get.parameters[0].name").value("categoryId"))
                .andExpect(jsonPath("$.components.schemas.AttributeTemplateCreateRequestVO.properties.options.type").value("array"))
                .andExpect(jsonPath("$.components.schemas.AttributeTemplateCreateRequestVO.properties.required.type").value("boolean"))
                .andExpect(jsonPath("$.components.schemas.AttributeTemplateResponseVO.properties.id.type").value("integer"))
                .andExpect(jsonPath("$.security[0].bearerAuth").isArray());
    }

    /** 真实 POST 并检查默认响应六个字段，返回数据库生成编号供后续 GET 核对。 */
    private long create(Long categoryId, String name) throws Exception {
        String response = postBody(json.writeValueAsString(Map.of("categoryId", categoryId, "name", name)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.id").isNumber())
                .andExpect(jsonPath("$.data.categoryId").value(categoryId))
                .andExpect(jsonPath("$.data.name").value(name.trim()))
                .andExpect(jsonPath("$.data.options").isArray()).andExpect(jsonPath("$.data.options").isEmpty())
                .andExpect(jsonPath("$.data.skuDimension").value(false))
                .andExpect(jsonPath("$.data.required").value(false))
                .andExpect(jsonPath("$.data.createdAt").doesNotExist())
                .andExpect(jsonPath("$.data.version").doesNotExist())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return json.readTree(response).path("data").path("id").longValue();
    }

    /** 创建请求默认使用有效卖家凭证，测试代码不打印 Token。 */
    private ResultActions postBody(String body) throws Exception {
        return mockMvc.perform(post(PATH).header("Authorization", "Bearer " + sellerToken)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    /** categoryId=null 表示确实不发送参数；否则按原始文本测试 MVC 绑定。 */
    private ResultActions getList(String token, String categoryId) throws Exception {
        var request = get(PATH).header("Authorization", "Bearer " + token);
        if (categoryId != null) {
            request.param("categoryId", categoryId);
        }
        return mockMvc.perform(request);
    }

    /** 失败前准备一条独立模板，比较完整元数据快照，避免空表掩盖误删除或部分修改。 */
    private void assertRejected(String body, int httpStatus, int code) throws Exception {
        seedTemplate();
        List<AttributeTemplate> before = snapshot();
        postBody(body).andExpect(status().is(httpStatus)).andExpect(jsonPath("$.code").value(code))
                .andExpect(jsonPath("$.data").value(nullValue()));
        assertEquals(before, snapshot());
        assertNull(UserContext.get());
    }

    /** 夹具不是 HTTP 验收证据，正常创建由 create 帮助方法走真实 POST 验证。 */
    private AttributeTemplate seedTemplate() {
        return templateRepository.save(AttributeTemplateDomainService.create(clothing, "保留模板", null, null, null));
    }

    /** 重新从真实仓储加载全部字段，不复用保存前的对象。 */
    private List<AttributeTemplate> snapshot() {
        return templateRepository.listByCategoryId(null);
    }

    /** 使用既有签发能力，不推断账号编号和卖家档案编号之间的关系。 */
    private String tokenFor(String role) {
        return tokenService.issue(new LoginUser(101L, 901L, role, "模板HTTP测试用户"));
    }
}
