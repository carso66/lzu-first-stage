package com.xingyun.training.product.server;

import com.xingyun.training.product.application.security.UserContext;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.common.model.LoginUser;
import com.xingyun.training.product.domain.aggregate.category.repository.CategoryRepository;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.domain.service.CategoryDomainService;
import com.xingyun.training.product.domain.service.TokenService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * 使用真实 Token、HTTP 调用链和 H2 验证修改接口，不 Mock Controller、门面或数据库。
 * 测试事务仅隔离测试数据；真实业务事务提交/回滚另由 CategoryUpdateTransactionTest 验证。
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:category_update_http_test;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE",
        "spring.cloud.nacos.discovery.enabled=false"
})
@AutoConfigureMockMvc
@Transactional
class CategoryUpdateHttpIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CategoryRepository repository;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Category clothing;
    private Category digital;
    private Category tops;
    private Category tshirt;
    private Category deepChild;
    private Category newParent;
    private String sellerToken;

    /** 每次准备独立类目树，所有编号使用数据库实际生成值，不假设自增起点。 */
    @BeforeEach
    void setUp() {
        UserContext.clear();
        clothing = save("服装", null);
        digital = save("数码", null);
        tops = save("上衣", clothing);
        tshirt = save("T恤", tops);
        deepChild = save("短袖T恤", tshirt);
        newParent = save("配件", digital);
        sellerToken = tokenFor("SELLER");
    }

    /** 任何断言失败也清理登录上下文，Token 不能泄漏给下一个测试。 */
    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    /** 修改基础字段，检查 VO 响应和实际落库，并确认禁用不级联。 */
    @Test
    void updatesBasicFieldsAndPreservesOtherData() throws Exception {
        // Arrange：保留父、子节点，证明本次只改目标基础信息。
        Category originalRoot = loaded(clothing.getId());
        Category originalChild = loaded(tshirt.getId());

        // Act + Assert：状态和排序 0 必须经过转换器真实传到 Cmd 和数据库。
        update(tops.getId(), """
                {"name":" 新上衣 ","sort":0,"status":0}
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.id").value(tops.getId()))
                .andExpect(jsonPath("$.data.name").value("新上衣"))
                .andExpect(jsonPath("$.data.parentId").value(clothing.getId()))
                .andExpect(jsonPath("$.data.level").value(2))
                .andExpect(jsonPath("$.data.sort").value(0))
                .andExpect(jsonPath("$.data.status").value(0))
                .andExpect(jsonPath("$.data.children").isEmpty());
        Category loaded = loaded(tops.getId());
        assertEquals("新上衣", loaded.getName());
        assertEquals(0, loaded.getSort());
        assertEquals(CommonStatus.DISABLED, loaded.getStatus());
        assertEquals(tops.getCreatedAt(), loaded.getCreatedAt());
        assertEquals(tops.getVersion(), loaded.getVersion());
        assertEquals(originalRoot, loaded(clothing.getId()));
        assertEquals(originalChild, loaded(tshirt.getId()));
        assertNull(UserContext.get());
    }

    /** 移动后查询类目树，验证 PUT 写入结果与 GET 树结构、各层级一致。 */
    @Test
    void movesSubtreeAndReturnsConsistentTree() throws Exception {
        // Arrange：新父是另一个根分支下的二级节点。
        String body = "{\"parentId\":" + newParent.getId() + "}";

        // Act：目标从二级变三级，两代子孙从三/四级变四/五级。
        update(tops.getId(), body)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.parentId").value(newParent.getId()))
                .andExpect(jsonPath("$.data.level").value(3));

        // Assert：重新读取数据库，子孙只改层级、不改直接父编号。
        assertEquals(4, loaded(tshirt.getId()).getLevel());
        assertEquals(5, loaded(deepChild.getId()).getLevel());
        assertEquals(tops.getId(), loaded(tshirt.getId()).getParentId());
        assertEquals(tshirt.getId(), loaded(deepChild.getId()).getParentId());

        // Assert：买家仍可读，树中的新路径和层级与数据库吻合。
        mockMvc.perform(get("/api/categories/tree")
                        .header("Authorization", "Bearer " + tokenFor("BUYER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data[0].id").value(clothing.getId()))
                .andExpect(jsonPath("$.data[0].children").isEmpty())
                .andExpect(jsonPath("$.data[1].id").value(digital.getId()))
                .andExpect(jsonPath("$.data[1].children[0].children[0].id").value(tops.getId()))
                .andExpect(jsonPath("$.data[1].children[0].children[0].children[0].level").value(4))
                .andExpect(jsonPath("$.data[1].children[0].children[0].children[0].children[0].level").value(5));
        assertNull(UserContext.get());
    }

    /** parentId=0 通过 HTTP 明确移动到顶级，不会在转换时丢失为 null。 */
    @Test
    void movesSubtreeToRoot() throws Exception {
        // Arrange + Act：其他修改字段省略。
        update(tops.getId(), "{\"parentId\":0}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.parentId").value(0))
                .andExpect(jsonPath("$.data.level").value(1));

        // Assert：子孙也上移一级。
        assertEquals(2, loaded(tshirt.getId()).getLevel());
        assertEquals(3, loaded(deepChild.getId()).getLevel());
        assertEquals(tops.getId(), loaded(tshirt.getId()).getParentId());
    }

    /** 同层换父时层级不变，子孙连更新时间也不刷新。 */
    @Test
    void keepsDescendantsUnchangedWhenMovingToSameLevelParent() throws Exception {
        // Arrange：新旧父都是一级节点。
        Category originalChild = loaded(tshirt.getId());
        Category originalDeepChild = loaded(deepChild.getId());

        // Act：仅更新目标父编号。
        update(tops.getId(), "{\"parentId\":" + digital.getId() + "}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.parentId").value(digital.getId()))
                .andExpect(jsonPath("$.data.level").value(2));

        // Assert：比较完整实体，防止不必要的子孙写入被漏检。
        assertEquals(originalChild, loaded(tshirt.getId()));
        assertEquals(originalDeepChild, loaded(deepChild.getId()));
    }

    /** 空对象、全部 null 和规范化后相同的值，都保持目标原值，不刷新时间。 */
    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"parentId\":null,\"name\":null,\"sort\":null,\"status\":null}",
            "{\"name\":\" 上衣 \",\"sort\":5,\"status\":1}"})
    void acceptsNoOpRequestsWithoutChangingStoredData(String body) throws Exception {
        // Arrange：固定更新时间，避免同毫秒写入造成“没变化”的假象。
        jdbcTemplate.update("UPDATE category SET updated_at = ? WHERE id = ?", 2000L, tops.getId());
        List<Category> before = snapshot();

        // Act + Assert：不能把修改请求的 null 填成创建默认值。
        update(tops.getId(), body)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.name").value("上衣"))
                .andExpect(jsonPath("$.data.parentId").value(clothing.getId()));
        assertEquals(before, snapshot());
    }

    /** 去空格后的 64 字符名称有效，VO 不能先按原始字符串长度错误拒绝。 */
    @Test
    void acceptsTrimmedNameAtLengthLimit() throws Exception {
        // Arrange：原字符串长度超过 64，但规范化后恰好为 64。
        String name = "名".repeat(64);

        // Act + Assert：HTTP 和 Cmd 的长度语义一致。
        update(tops.getId(), "{\"name\":\" " + name + " \"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value(name));
        assertEquals(name, loaded(tops.getId()).getName());
    }

    /** 新增角色限制不会妨碍只更新自己的排序；同级查重必须排除自身。 */
    @Test
    void allowsKeepingOwnNameWhileChangingSort() throws Exception {
        // Arrange + Act：自己的原名称不构成同级重名。
        update(tops.getId(), "{\"name\":\"上衣\",\"sort\":-2}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.sort").value(-2));

        // Assert：负排序沿用现有约定。
        assertEquals(-2, loaded(tops.getId()).getSort());
    }

    /** 未登录不能修改，原数据全部保持不变。 */
    @Test
    void rejectsMissingTokenWithoutChangingData() throws Exception {
        // Arrange：输入合法，唯一缺失项是 Token。
        List<Category> before = snapshot();

        // Act + Assert：认证在进入 Controller 前完成。
        mockMvc.perform(put("/api/categories/{id}", tops.getId())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"新名称\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401))
                .andExpect(jsonPath("$.data").value(nullValue()));
        assertEquals(before, snapshot());
    }

    /** 已认证买家无写权限，不能修改基础字段或移动整棵树。 */
    @Test
    void rejectsBuyerWithoutChangingData() throws Exception {
        // Arrange：有效买家 Token。
        List<Category> before = snapshot();

        // Act + Assert：403 不仅体现在响应，也要检查数据库未变。
        mockMvc.perform(put("/api/categories/{id}", tops.getId())
                        .header("Authorization", "Bearer " + tokenFor("BUYER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"parentId\":0}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403))
                .andExpect(jsonPath("$.data").value(nullValue()));
        assertEquals(before, snapshot());
        assertNull(UserContext.get());
    }

    /** 空修改也必须确认目标存在。 */
    @Test
    void rejectsMissingTarget() throws Exception {
        // Arrange + Act + Assert：使用确定未创建的正整数编号。
        assertRejected(Long.MAX_VALUE, "{}", 404, 4001);
    }

    /** 自己和任意深度子孙都不能作为新父，所有拒绝均不改变数据库。 */
    @ParameterizedTest
    @ValueSource(strings = {"self", "child", "deepChild"})
    void rejectsCyclicMove(String target) throws Exception {
        // Arrange：选取不同深度的非法新父。
        Long parentId = switch (target) {
            case "self" -> tops.getId();
            case "child" -> tshirt.getId();
            case "deepChild" -> deepChild.getId();
            default -> throw new AssertionError("未覆盖的场景：" + target);
        };

        // Act + Assert：统一返回类目成环业务码。
        assertRejected(tops.getId(), "{\"parentId\":" + parentId + "}", 400, 4003);
    }

    /** 找不到指定新父时不能降级成顶级类目。 */
    @Test
    void rejectsMissingParent() throws Exception {
        // Arrange + Act + Assert：原目标存在，只有新父缺失。
        assertRejected(tops.getId(), "{\"parentId\":" + Long.MAX_VALUE + "}", 404, 4001);
    }

    /** 显式提交禁用父节点，无论是换父还是原父，都应拒绝。 */
    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void rejectsExplicitDisabledParent(boolean originalParent) throws Exception {
        // Arrange：直接准备禁用数据，不借助未验收的外部接口。
        Long parentId = originalParent ? clothing.getId() : digital.getId();
        repository.update(parentId, category -> category.setStatus(CommonStatus.DISABLED));

        // Act + Assert：明确传入的非零父节点必须启用。
        assertRejected(tops.getId(), "{\"parentId\":" + parentId + "}", 403, 403);
    }

    /** 旧父禁用，但请求没有修改父节点时，仍允许修改基础信息。 */
    @Test
    void allowsBasicUpdateWhenUnspecifiedOriginalParentIsDisabled() throws Exception {
        // Arrange：旧父禁用，子节点仍启用。
        repository.update(clothing.getId(), category -> category.setStatus(CommonStatus.DISABLED));

        // Act + Assert：省略父编号和显式重提父编号的语义不同。
        update(tops.getId(), "{\"sort\":0}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.sort").value(0));
        assertEquals(clothing.getId(), loaded(tops.getId()).getParentId());
    }

    /** 原地改名或换父后，都对最终父编号和名称查重，并拒绝同级重名。 */
    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void rejectsDuplicateFinalSiblingName(boolean moving) throws Exception {
        // Arrange：为目标即将使用的最终父节点准备同名的另一条记录。
        Category parent = moving ? digital : clothing;
        save("已占用名称", parent);
        String parentField = moving ? ",\"parentId\":" + parent.getId() : "";

        // Act + Assert：去空格后再查重，不能部分修改后才失败。
        assertRejected(tops.getId(), "{\"name\":\" 已占用名称 \"" + parentField + "}", 409, 4002);
    }

    /** 名称规范化后超过 64 字符时拒绝，不依赖数据库截断。 */
    @Test
    void rejectsOverlongName() throws Exception {
        // Arrange + Act + Assert：与 64 字符通过场景形成边界对照。
        assertRejected(tops.getId(), "{\"name\":\"" + "名".repeat(65) + "\"}", 400, 400);
    }

    /** 校验失败、错误 JSON 和类型错误都统一返回参数错误，不返回500或静默截断。 */
    @ParameterizedTest
    @ValueSource(strings = {"{\"parentId\":-1}", "{\"status\":-1}", "{\"status\":2}",
            "{\"name\":\"\"}", "{\"name\":\"   \"}", "{", "[]", "null", "",
            "{\"parentId\":1.5}", "{\"sort\":2.5}", "{\"status\":0.5}",
            "{\"parentId\":\"abc\"}", "{\"sort\":true}", "{\"name\":{}}",
            "{\"status\":[]}", "{\"sort\":2147483648}", "{\"parentId\":9223372036854775808}"})
    void rejectsInvalidBodyWithoutChangingData(String body) throws Exception {
        // Arrange + Act + Assert：每个参数独立执行，比较完整数据库快照。
        assertRejected(tops.getId(), body, 400, 400);
    }

    /** 非正数、非整数文本或超出 long 的路径编号均为400，不泄露转换异常。 */
    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "abc", "1.5", "9223372036854775808"})
    void rejectsInvalidPathId(String id) throws Exception {
        // Arrange + Act + Assert：同时覆盖 Cmd 参数错误和 MVC 类型绑定错误。
        assertRejected(id, "{}", 400, 400);
    }

    /** 新增共享 JSON 配置后，创建接口的整数参数也不能被小数静默截断。 */
    @Test
    void rejectsFractionalIntegerOnExistingCreateEndpoint() throws Exception {
        // Arrange：验证共享配置在既有 HTTP 入口上的明确影响。
        List<Category> before = snapshot();

        // Act + Assert：不是只为 PUT 手写的临时判断，既有正常创建另有回归测试。
        mockMvc.perform(post("/api/categories")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"不能截断排序\",\"sort\":1.5}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
        assertEquals(before, snapshot());
    }

    /** 确认 Swagger/OpenAPI 文档确实暴露新 PUT 路径及规范的中文分组。 */
    @Test
    void exposesUpdateEndpointInOpenApi() throws Exception {
        // Arrange + Act：读取实际生成的 OpenAPI，不以注解存在代替路由可见验证。
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/categories/{id}'].put.summary").value("修改类目"))
                .andExpect(jsonPath("$.paths['/api/categories/{id}'].put.tags[0]").value("类目接口"));
    }

    /** 默认以真实卖家 Token 请求 PUT，不打印 Token。 */
    private ResultActions update(Object id, String body) throws Exception {
        return mockMvc.perform(put("/api/categories/{id}", id)
                .header("Authorization", "Bearer " + sellerToken)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    /** 拒绝场景同时检查响应、完整数据库不变和上下文清理。 */
    private void assertRejected(Object id, String body, int httpStatus, int code) throws Exception {
        List<Category> before = snapshot();
        update(id, body)
                .andExpect(status().is(httpStatus))
                .andExpect(jsonPath("$.code").value(code))
                .andExpect(jsonPath("$.data").value(nullValue()));
        assertEquals(before, snapshot());
        assertNull(UserContext.get());
    }

    /** 使用课程现有 Token 服务签发测试身份，不假设账号编号等于卖家档案编号。 */
    private String tokenFor(String role) {
        return tokenService.issue(new LoginUser(101L, 101L, role, "HTTP测试用户"));
    }

    /** 真实新增并回填编号；没有 HTTP 行为的夹具准备不计入接口验收结果。 */
    private Category save(String name, Category parent) {
        return repository.save(CategoryDomainService.create(name, parent, 5));
    }

    /** 重新读取实际持久化结果，不复用旧对象引用。 */
    private Category loaded(Long id) {
        return repository.findById(id).orElseThrow(() -> new AssertionError("类目缺失：" + id));
    }

    /** 比较完整领域字段，包含更新时间和版本，防止部分修改被漏检。 */
    private List<Category> snapshot() {
        return repository.findAll().stream().sorted(Comparator.comparing(Category::getId)).toList();
    }
}
