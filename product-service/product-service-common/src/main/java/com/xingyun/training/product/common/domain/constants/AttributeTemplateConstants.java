package com.xingyun.training.product.common.domain.constants;

/** 属性模板自身的约束，不借用类目的常量以避免两个聚合被意外绑定。 */
public final class AttributeTemplateConstants {

    /** 属性名最大长度，与 attribute_template.name 和已确认的接口约定一致。 */
    public static final int MAX_NAME_LENGTH = 64;

    /** 常量类无需创建实例。 */
    private AttributeTemplateConstants() {
    }
}
