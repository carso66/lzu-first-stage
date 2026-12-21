package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import com.xingyun.training.product.infrastructure.db.entity.AttributeTemplatePO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** 运行真实 MapStruct 和 JSON 转换，不 Mock 转换器，也不启动 Spring。 */
class AttributeTemplatePOConverterTest {
    private final AttributeTemplatePOConverter converter = AttributeTemplatePOConverter.INSTANCE;

    /** 双向检查全部字段，避免只验证业务名称而遗漏元数据或 required_flag。 */
    @Test
    void copiesAllFieldsInBothDirections() {
        AttributeTemplate template = new AttributeTemplate();
        template.setId(20L);
        template.setCategoryId(10L);
        template.setName("颜色");
        template.setOptions(List.of("红", "蓝"));
        template.setSkuDimension(true);
        template.setRequired(false);
        template.setCreatedAt(1000L);
        template.setUpdatedAt(2000L);
        template.setVersion(3);

        AttributeTemplatePO po = converter.toPO(template);

        assertEquals(20L, po.getId());
        assertEquals(10L, po.getCategoryId());
        assertEquals("颜色", po.getName());
        assertEquals("[\"红\",\"蓝\"]", po.getOptions());
        assertEquals(1, po.getSkuDimension());
        assertEquals(0, po.getRequiredFlag());
        assertEquals(1000L, po.getCreatedAt());
        assertEquals(2000L, po.getUpdatedAt());
        assertEquals(3, po.getVersion());
        assertEquals(template, converter.toDomain(po));
    }

    /** MapStruct 对 null 对象沿用 null，不构造虚假模板。 */
    @Test
    void returnsNullForNullObjects() {
        assertNull(converter.toPO(null));
        assertNull(converter.toDomain(null));
    }

    /** 空字段写入规范值；数据库 SQL NULL 则按负责人决定兼容为空列表 / false。 */
    @Test
    void normalizesMissingValuesOnWriteAndSqlNullOnRead() {
        AttributeTemplatePO written = converter.toPO(new AttributeTemplate());
        assertEquals("[]", written.getOptions());
        assertEquals(0, written.getSkuDimension());
        assertEquals(0, written.getRequiredFlag());

        AttributeTemplate first = converter.toDomain(new AttributeTemplatePO());
        AttributeTemplate second = converter.toDomain(new AttributeTemplatePO());
        assertTrue(first.getOptions().isEmpty());
        assertFalse(first.getSkuDimension());
        assertFalse(first.getRequired());
        first.getOptions().add("独立集合");
        assertTrue(second.getOptions().isEmpty());
    }

    /** 两个标记互不推导，四种组合均独立转换为整数并能还原。 */
    @ParameterizedTest
    @CsvSource({"true,true,1,1", "true,false,1,0", "false,true,0,1", "false,false,0,0"})
    void mapsIndependentFlags(boolean sku, boolean required, int skuCode, int requiredCode) {
        AttributeTemplate template = new AttributeTemplate();
        template.setOptions(new ArrayList<>());
        template.setSkuDimension(sku);
        template.setRequired(required);
        AttributeTemplatePO po = converter.toPO(template);
        assertEquals(skuCode, po.getSkuDimension());
        assertEquals(requiredCode, po.getRequiredFlag());
        AttributeTemplate loaded = converter.toDomain(po);
        assertEquals(sku, loaded.getSkuDimension());
        assertEquals(required, loaded.getRequired());
    }

    /** 标准 JSON 转义保留中文、引号、换行、反斜线、空白、重复与 null 成员。 */
    @Test
    void roundTripsSpecialMembersWithoutChangingInput() {
        List<String> options = new ArrayList<>(Arrays.asList(
                "中文", "a\"b", "c\\d", "换\n行", "", "  ", null, "中文"));
        List<String> before = new ArrayList<>(options);
        List<String> restored = AttributeOptionsJsonConverter.fromJson(
                AttributeOptionsJsonConverter.toJson(options));
        assertEquals(before, options);
        assertEquals(before, restored);
        assertNotSame(options, restored);
        assertEquals("[]", AttributeOptionsJsonConverter.toJson(List.of()));
        assertTrue(AttributeOptionsJsonConverter.fromJson(" [ ] ").isEmpty());
    }

    /** SQL NULL 有明确兼容规则，但空串不等于 SQL NULL，不能吞掉坏数据。 */
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "null", "{}", "123", "true", "\"text\"", "[", "[\"a\",]",
            "[1]", "[true]", "[{}]", "[[]]", "[] []", "[] garbage"})
    void distinguishesSqlNullFromInvalidStoredJson(String json) {
        AttributeTemplatePO po = new AttributeTemplatePO();
        po.setOptions(json);
        if (json == null) {
            assertTrue(converter.toDomain(po).getOptions().isEmpty());
        } else {
            BizException exception = assertThrows(BizException.class, () -> converter.toDomain(po));
            assertEquals(ErrorCode.INTERNAL_ERROR.getCode(), exception.getCode());
            assertEquals("属性模板可选值持久化数据异常", exception.getMessage());
        }
    }

    /** 对两个标记都拒绝未知整数，不把损坏值默认为 false 或 true。 */
    @ParameterizedTest
    @ValueSource(ints = {-1, 2, 127})
    void rejectsInvalidStoredFlags(int invalidCode) {
        AttributeTemplatePO po = new AttributeTemplatePO();
        po.setSkuDimension(invalidCode);
        BizException skuError = assertThrows(BizException.class, () -> converter.toDomain(po));
        assertEquals(ErrorCode.INTERNAL_ERROR.getCode(), skuError.getCode());
        po.setSkuDimension(0);
        po.setRequiredFlag(invalidCode);
        BizException requiredError = assertThrows(BizException.class, () -> converter.toDomain(po));
        assertEquals(ErrorCode.INTERNAL_ERROR.getCode(), requiredError.getCode());
    }
}
