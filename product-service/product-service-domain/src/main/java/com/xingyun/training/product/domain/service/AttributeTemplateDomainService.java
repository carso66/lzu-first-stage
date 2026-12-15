package com.xingyun.training.product.domain.service;

import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;

/**
 * <p> @description 属性池领域规则：无状态静态方法。
 * <p> 第 9 步补齐规则体：属性池内名称唯一 4005、默认值补齐。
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
        if (nameExists) {
            throw new BizException(ProductServiceErrorCode.ATTRIBUTE_NAME_EXISTS);
        }
    }

    /**
     * 补齐默认值：skuDimension 为空按 false 处理。
     */
    public static AttributeTemplate fillDefaults(AttributeTemplate template) {
        if (template == null) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
        if (template.getSkuDimension() == null) {
            template.setSkuDimension(Boolean.FALSE);
        }
        return template;
    }
}
