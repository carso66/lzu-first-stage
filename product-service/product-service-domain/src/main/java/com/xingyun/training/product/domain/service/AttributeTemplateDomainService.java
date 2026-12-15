package com.xingyun.training.product.domain.service;

import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;

/**
 * <p> @description 属性池领域规则：无状态静态方法。
 * <p> 本步（第 4 步）只定义签名，方法体在第 9 步实现。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public final class AttributeTemplateDomainService {

    private AttributeTemplateDomainService() {
    }

    /**
     * 属性池内名称唯一校验：已存在同名抛 ATTRIBUTE_NAME_EXISTS。
     */
    public static void checkNameUnique(boolean nameExists) {
        throw new UnsupportedOperationException("TODO: 第 9 步实现");
    }

    /**
     * 补齐默认值：skuDimension 为空按 false 处理。
     */
    public static AttributeTemplate fillDefaults(AttributeTemplate template) {
        throw new UnsupportedOperationException("TODO: 第 9 步实现");
    }
}
