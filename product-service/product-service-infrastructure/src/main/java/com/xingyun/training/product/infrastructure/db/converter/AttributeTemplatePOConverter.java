package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.common.util.JsonUtils;
import com.xingyun.training.product.domain.model.attribute.AttributeTemplate;
import com.xingyun.training.product.infrastructure.db.entity.AttributeTemplatePO;

/**
 * <p> @description 属性模板 Domain <-> PO 转换器（静态 INSTANCE，含 options JSON 与布尔位互转）。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public final class AttributeTemplatePOConverter {

    /** 静态转换器实例。 */
    public static final AttributeTemplatePOConverter INSTANCE = new AttributeTemplatePOConverter();

    private AttributeTemplatePOConverter() {
    }

    /** 领域对象转 PO。 */
    public AttributeTemplatePO toPO(AttributeTemplate template) {
        if (template == null) {
            return null;
        }
        AttributeTemplatePO po = new AttributeTemplatePO();
        po.setId(template.getId());
        po.setCategoryId(template.getCategoryId());
        po.setName(template.getName());
        po.setOptions(JsonUtils.toJson(template.getOptions()));
        po.setSkuDimension(toFlag(template.getSkuDimension()));
        po.setRequiredFlag(toFlag(template.getRequired()));
        po.setCreatedAt(template.getCreatedAt());
        po.setUpdatedAt(template.getUpdatedAt());
        po.setVersion(template.getVersion());
        return po;
    }

    /** PO 转领域对象。 */
    public AttributeTemplate toDomain(AttributeTemplatePO po) {
        if (po == null) {
            return null;
        }
        AttributeTemplate template = new AttributeTemplate();
        template.setId(po.getId());
        template.setCategoryId(po.getCategoryId());
        template.setName(po.getName());
        template.setOptions(JsonUtils.toList(po.getOptions()));
        template.setSkuDimension(po.getSkuDimension() != null && po.getSkuDimension() == 1);
        template.setRequired(po.getRequiredFlag() != null && po.getRequiredFlag() == 1);
        template.setCreatedAt(po.getCreatedAt());
        template.setUpdatedAt(po.getUpdatedAt());
        template.setVersion(po.getVersion());
        return template;
    }

    private Integer toFlag(Boolean value) {
        return value == null ? 0 : (value ? 1 : 0);
    }
}