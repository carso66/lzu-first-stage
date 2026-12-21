package com.xingyun.training.product.domain.service;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** 纯 JUnit 验证属性模板创建，不启动 Spring，不模拟数据库或跨服务调用。 */
class AttributeTemplateDomainServiceTest {

    /** 名称规范化、空集合和布尔默认值由领域规则统一确定。 */
    @Test
    void createsTemplateWithDefaults() {
        // Arrange：调用方已经查询到真实类目。
        Category category = category(CommonStatus.ENABLED);

        // Act：可选字段均未提供。
        AttributeTemplate template = AttributeTemplateDomainService.create(
                category, " 颜色 ", null, null, null);

        // Assert：只创建领域对象，不提前生成持久化元数据。
        assertEquals(30L, template.getCategoryId());
        assertEquals("颜色", template.getName());
        assertNotNull(template.getOptions());
        assertTrue(template.getOptions().isEmpty());
        assertEquals(Boolean.FALSE, template.getSkuDimension());
        assertEquals(Boolean.FALSE, template.getRequired());
        assertNull(template.getId());
        assertNull(template.getCreatedAt());
        assertNull(template.getUpdatedAt());
        assertNull(template.getVersion());
    }

    /** 两个业务标记互相独立，不根据必填或规格标记自动推断另一个值。 */
    @ParameterizedTest
    @CsvSource({"true, true", "true, false", "false, true", "false, false"})
    void preservesExplicitFlags(boolean skuDimension, boolean required) {
        // Arrange：准备明确传入的可选值与标记。
        List<String> options = List.of("红色", "蓝色");

        // Act：不自动生成任何 SKU 组合。
        AttributeTemplate template = AttributeTemplateDomainService.create(
                category(CommonStatus.ENABLED), "颜色", options, skuDimension, required);

        // Assert：两个标记均完整保留。
        assertEquals(options, template.getOptions());
        assertEquals(skuDimension, template.getSkuDimension());
        assertEquals(required, template.getRequired());
    }

    /** 类目不要求启用，不能照搬创建子类目时的 assertEnabled 规则。 */
    @Test
    void allowsDisabledCategoryWithoutChangingIt() {
        // Arrange：已有类目被禁用，但 PRD 对模板仅要求类目存在。
        Category category = category(CommonStatus.DISABLED);
        Category expected = category(CommonStatus.DISABLED);

        // Act：仍允许配置属性模板。
        AttributeTemplate template = AttributeTemplateDomainService.create(
                category, "面料", null, false, false);

        // Assert：模板正确关联类目，原类目所有字段保持原值。
        assertEquals(30L, template.getCategoryId());
        assertEquals(expected, category);
    }

    /** 不存在的类目拒绝创建，而不是创建一个无归属模板。 */
    @Test
    void rejectsMissingCategory() {
        // Arrange + Act + Assert：使用精确业务码区分类目缺失和参数非法。
        assertCode(ErrorCode.CATEGORY_NOT_FOUND, () ->
                AttributeTemplateDomainService.create(null, "颜色", null, null, null));
    }

    /** 类目对象必须具备持久化后的正整数编号，不接受未保存对象。 */
    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {0L, -1L})
    void rejectsCategoryWithoutValidId(Long id) {
        // Arrange：模拟调用方错误地传入未持久化或非法类目。
        Category category = category(CommonStatus.ENABLED);
        category.setId(id);

        // Act + Assert：明确返回参数错误，不生成模板。
        assertCode(ErrorCode.PARAM_ERROR, () ->
                AttributeTemplateDomainService.create(category, "颜色", null, null, null));
    }

    /** null、空字符串和纯空白名称统一拒绝，用参数化测试避免重复样板。 */
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t\n", "\u2003"})
    void rejectsMissingOrBlankName(String name) {
        // Arrange + Act + Assert：失败原因必须是名称参数错误，而不是其他异常。
        assertCode(ErrorCode.PARAM_ERROR, () -> AttributeTemplateDomainService.create(
                category(CommonStatus.ENABLED), name, null, null, null));
    }

    /** 先 trim 再检查 64 字符边界，不按输入原串长度提前拒绝。 */
    @Test
    void acceptsNameAtMaximumNormalizedLength() {
        // Arrange：原串包含首尾空格，去掉后恰好 64 字符。
        String name = "名".repeat(64);

        // Act：执行领域规范化。
        AttributeTemplate template = AttributeTemplateDomainService.create(
                category(CommonStatus.ENABLED), " " + name + " ", null, null, null);

        // Assert：规范化后合法，名称完整保留。
        assertEquals(name, template.getName());
    }

    /** 超过表字段与方案约定长度时，不依赖数据库截断。 */
    @Test
    void rejectsNameOverMaximumLength() {
        // Arrange + Act + Assert：与 64 字符合法用例形成边界对照。
        assertCode(ErrorCode.PARAM_ERROR, () -> AttributeTemplateDomainService.create(
                category(CommonStatus.ENABLED), "名".repeat(65), null, null, null));
    }

    /** 复制可选值集合，调用方改变原 List 不会改动已经创建的模板。 */
    @Test
    void copiesOptionsWithoutSharingMutableList() {
        // Arrange：模拟 HTTP 请求解析出的可变 List。
        List<String> options = new ArrayList<>(List.of("红色", "蓝色"));
        AttributeTemplate template = AttributeTemplateDomainService.create(
                category(CommonStatus.ENABLED), "颜色", options, true, true);

        // Act：调用方和模板分别修改各自列表。
        options.set(0, "黑色");
        template.getOptions().add("白色");

        // Assert：两个 List 相互独立，但元素顺序和原始值原样保存。
        assertNotSame(options, template.getOptions());
        assertEquals(List.of("黑色", "蓝色"), options);
        assertEquals(List.of("红色", "蓝色", "白色"), template.getOptions());
    }

    /** 本轮不对可选值擅自 trim、去重或增加成员校验，也不丢弃特殊字符。 */
    @Test
    void preservesOptionValuesAndOrderWithoutAddingValidation() {
        // Arrange：这些数据不定义成“推荐输入”，这里只证明没有擅自扩充拒绝规则。
        List<String> options = Arrays.asList(" 红色 ", "红色", "", null, "\"引号\"\\路径", "中文");

        // Act：复制保存，JSON 编解码属于后续基础设施职责。
        AttributeTemplate template = AttributeTemplateDomainService.create(
                category(CommonStatus.ENABLED), "颜色", options, true, false);

        // Assert：原集合与结果内容一致，不产生副作用。
        assertEquals(options, template.getOptions());
        assertNotSame(options, template.getOptions());
    }

    /** 必填或规格维度不隐含 options 必须非空，避免添加未确认的规则。 */
    @Test
    void allowsEmptyOptionsWithBothFlagsEnabled() {
        // Arrange + Act：文本型必填属性同样可以没有可选值列表。
        AttributeTemplate template = AttributeTemplateDomainService.create(
                category(CommonStatus.ENABLED), "颜色", List.of(), true, true);

        // Assert：如需限制此组合，应另行确认需求，而不是在本轮暗中拒绝。
        assertTrue(template.getOptions().isEmpty());
        assertEquals(Boolean.TRUE, template.getSkuDimension());
        assertEquals(Boolean.TRUE, template.getRequired());
    }

    /** 多次创建的空可选值列表不共享，避免一个模板修改影响另一个模板。 */
    @Test
    void createsIndependentDefaultOptionsLists() {
        // Arrange：同一类目下构造两个新模板。
        Category category = category(CommonStatus.ENABLED);
        AttributeTemplate first = AttributeTemplateDomainService.create(category, "颜色", null, null, null);
        AttributeTemplate second = AttributeTemplateDomainService.create(category, "面料", null, null, null);

        // Act：模板本身是教学项目的数据对象，允许对自己的 List 赋值或修改。
        first.getOptions().add("红色");

        // Assert：默认集合不是共享的全局可变对象。
        assertTrue(second.getOptions().isEmpty());
        assertNotSame(first.getOptions(), second.getOptions());
    }

    /** 每次独立构造已有类目，避免断言双方引用同一对象。 */
    private Category category(CommonStatus status) {
        Category category = new Category();
        category.setId(30L);
        category.setParentId(20L);
        category.setName("T恤");
        category.setLevel(3);
        category.setSort(5);
        category.setStatus(status);
        category.setCreatedAt(1000L);
        category.setUpdatedAt(2000L);
        category.setVersion(0);
        return category;
    }

    /** 精确检查业务码，不将空指针等其他运行时异常误认作预期拒绝。 */
    private void assertCode(ErrorCode expected, Runnable action) {
        BizException exception = assertThrows(BizException.class, action::run);
        assertEquals(expected.getCode(), exception.getCode());
    }
}
