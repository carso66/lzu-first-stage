package com.xingyun.training.product.server;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.domain.aggregate.attribute.repository.AttributeTemplateRepository;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import com.xingyun.training.product.domain.aggregate.category.repository.CategoryRepository;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.domain.model.BaseEntity;
import com.xingyun.training.product.domain.service.AttributeTemplateDomainService;
import com.xingyun.training.product.domain.service.CategoryDomainService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** 独立内存 H2 验证真实 SQL、JSON 存储、筛选排序和唯一约束，不依赖运行中的服务。 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:attribute_template_repository_test;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE",
        "spring.cloud.nacos.discovery.enabled=false"
})
@Transactional
class AttributeTemplateRepositoryIntegrationTest {
    @Autowired
    private AttributeTemplateRepository repository;
    @Autowired
    private CategoryRepository categoryRepository;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    /** 保存后检查元数据及底层列，再由真实仓储读取完整对象。 */
    @Test
    void savesAndLoadsAllFieldsWithJson() {
        Category category = category("服装");
        AttributeTemplate template = AttributeTemplateDomainService.create(category, " 颜色 ",
                Arrays.asList("红", "a\"b", "c\\d", "换\n行", null, ""), true, false);
        long before = System.currentTimeMillis();

        assertSame(template, repository.save(template));
        assertNotNull(template.getId());
        assertTrue(template.getId() > 0);
        assertTrue(template.getCreatedAt() >= before);
        assertTrue(template.getCreatedAt() <= System.currentTimeMillis());
        assertEquals(template.getCreatedAt(), template.getUpdatedAt());
        assertEquals(BaseEntity.INITIAL_VERSION, template.getVersion());
        assertEquals(template, repository.findById(template.getId()).orElseThrow());
        assertEquals("[\"红\",\"a\\\"b\",\"c\\\\d\",\"换\\n行\",null,\"\"]",
                jdbcTemplate.queryForObject("SELECT options FROM attribute_template WHERE id=?",
                        String.class, template.getId()));
        assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT sku_dimension FROM attribute_template WHERE id=?", Integer.class, template.getId()));
        assertEquals(0, jdbcTemplate.queryForObject(
                "SELECT required_flag FROM attribute_template WHERE id=?", Integer.class, template.getId()));
    }

    /** 默认列表和标记不是只在内存正确，数据库中也明确保存 []、0、0。 */
    @Test
    void persistsDefaults() {
        AttributeTemplate saved = save(category("服装"), "品牌");
        assertEquals("[]", jdbcTemplate.queryForObject(
                "SELECT options FROM attribute_template WHERE id=?", String.class, saved.getId()));
        AttributeTemplate loaded = repository.findById(saved.getId()).orElseThrow();
        assertTrue(loaded.getOptions().isEmpty());
        assertFalse(loaded.getSkuDimension());
        assertFalse(loaded.getRequired());
    }

    /** 两个布尔列均真实保存为 0/1，不能只因表默认值为 0 而误以为写入成功。 */
    @ParameterizedTest
    @CsvSource({"true,true,1,1", "true,false,1,0", "false,true,0,1", "false,false,0,0"})
    void persistsIndependentFlags(boolean sku, boolean required, int skuCode, int requiredCode) {
        AttributeTemplate saved = repository.save(AttributeTemplateDomainService.create(
                category("服装"), "颜色", null, sku, required));
        assertEquals(skuCode, jdbcTemplate.queryForObject(
                "SELECT sku_dimension FROM attribute_template WHERE id=?", Integer.class, saved.getId()));
        assertEquals(requiredCode, jdbcTemplate.queryForObject(
                "SELECT required_flag FROM attribute_template WHERE id=?", Integer.class, saved.getId()));
        AttributeTemplate loaded = repository.findById(saved.getId()).orElseThrow();
        assertEquals(sku, loaded.getSkuDimension());
        assertEquals(required, loaded.getRequired());
    }

    /** 明确验证不存在和空列表；列表查询不额外要求类目存在。 */
    @Test
    void returnsEmptyResultsWithoutInventingRecords() {
        assertTrue(repository.findById(Long.MAX_VALUE).isEmpty());
        assertTrue(repository.listByCategoryId(null).isEmpty());
        assertTrue(repository.listByCategoryId(Long.MAX_VALUE).isEmpty());
        assertFalse(repository.existsByCategoryIdAndName(Long.MAX_VALUE, "颜色"));
    }

    /** 交错保存两个类目的模板，查询全部或指定类目都必须按实际编号升序。 */
    @Test
    void listsAllOrExactCategoryInAscendingIdOrder() {
        Category clothing = category("服装");
        Category digital = category("数码");
        AttributeTemplate first = save(clothing, "颜色");
        AttributeTemplate second = save(digital, "功率");
        AttributeTemplate third = save(clothing, "尺码");

        assertEquals(List.of(first.getId(), second.getId(), third.getId()),
                ids(repository.listByCategoryId(null)));
        assertEquals(List.of(first.getId(), third.getId()),
                ids(repository.listByCategoryId(clothing.getId())));
        assertEquals(List.of(second.getId()), ids(repository.listByCategoryId(digital.getId())));
    }

    /** 应用查重不能代替数据库唯一索引；直接绕过查重也不能同类目插入重名。 */
    @Test
    void databaseRejectsDuplicateNameInSameCategory() {
        Category category = category("服装");
        AttributeTemplate first = save(category, "颜色");
        AttributeTemplate duplicate = AttributeTemplateDomainService.create(
                category, " 颜色 ", null, null, null);

        assertThrows(DuplicateKeyException.class, () -> repository.save(duplicate));
        assertNull(duplicate.getId());
        assertNull(duplicate.getCreatedAt());
        assertNull(duplicate.getUpdatedAt());
        assertNull(duplicate.getVersion());
        assertEquals(List.of(first.getId()), ids(repository.listByCategoryId(category.getId())));
    }

    /** 不同类目允许同名；exists 的两个条件必须同时生效。 */
    @Test
    void allowsSameNameInDifferentCategoriesAndScopesExists() {
        Category clothing = category("服装");
        Category digital = category("数码");
        save(clothing, "颜色");
        assertTrue(repository.existsByCategoryIdAndName(clothing.getId(), "颜色"));
        assertFalse(repository.existsByCategoryIdAndName(clothing.getId(), "尺码"));
        assertFalse(repository.existsByCategoryIdAndName(digital.getId(), "颜色"));
        assertNotNull(save(digital, "颜色").getId());
        assertTrue(repository.existsByCategoryIdAndName(digital.getId(), "颜色"));
    }

    /** SQL NULL 的兼容不是只测 helper：从实际数据库读取也返回空列表 / false。 */
    @Test
    void readsSqlNullAsEmptyOptionsAndFalseFlags() {
        AttributeTemplate saved = save(category("服装"), "颜色");
        jdbcTemplate.update("UPDATE attribute_template SET options=NULL, sku_dimension=NULL, required_flag=NULL WHERE id=?",
                saved.getId());
        AttributeTemplate loaded = repository.findById(saved.getId()).orElseThrow();
        assertTrue(loaded.getOptions().isEmpty());
        assertFalse(loaded.getSkuDimension());
        assertFalse(loaded.getRequired());
    }

    /** 人为写入损坏数据，按编号和列表读取都必须明确失败，不能返回缺少属性的假结果。 */
    @ParameterizedTest
    @ValueSource(strings = {"", "null", "{", "{}", "[1]", "[] []"})
    void rejectsCorruptJsonOnFindAndList(String invalidJson) {
        AttributeTemplate saved = save(category("服装"), "颜色");
        jdbcTemplate.update("UPDATE attribute_template SET options=? WHERE id=?", invalidJson, saved.getId());
        assertPersistenceError(() -> repository.findById(saved.getId()));
        assertPersistenceError(() -> repository.listByCategoryId(saved.getCategoryId()));
    }

    /** 两个持久化标记都不允许使用 0/1 之外的值。 */
    @ParameterizedTest
    @ValueSource(strings = {"sku_dimension", "required_flag"})
    void rejectsInvalidStoredFlag(String column) {
        AttributeTemplate saved = save(category("服装"), "颜色");
        // 列名仅来自测试内固定枚举，不接收外部输入；值仍用绑定参数。
        jdbcTemplate.update("UPDATE attribute_template SET " + column + "=2 WHERE id=?", saved.getId());
        assertPersistenceError(() -> repository.findById(saved.getId()));
        assertPersistenceError(() -> repository.listByCategoryId(null));
    }

    /** 每条用例由测试事务隔离，不依赖跨测试固定编号或执行顺序。 */
    private Category category(String name) {
        return categoryRepository.save(CategoryDomainService.create(name, null, 0));
    }

    /** 通过已审阅领域规则构造，再调用真实仓储，不伪造数据库编号。 */
    private AttributeTemplate save(Category category, String name) {
        return repository.save(AttributeTemplateDomainService.create(category, name, null, null, null));
    }

    /** 保留仓储实际返回顺序，不在测试中排序而掩盖 SQL 缺少 ORDER BY。 */
    private List<Long> ids(List<AttributeTemplate> templates) {
        return templates.stream().map(AttributeTemplate::getId).toList();
    }

    /** 检查精确内部错误码，不接受参数错误或任意其他异常冒充通过。 */
    private void assertPersistenceError(org.junit.jupiter.api.function.Executable action) {
        BizException exception = assertThrows(BizException.class, action);
        assertEquals(ErrorCode.INTERNAL_ERROR.getCode(), exception.getCode());
    }
}
