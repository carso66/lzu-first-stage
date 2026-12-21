package com.xingyun.training.product.domain.service;

import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;

/**
 * <p> @description 属性模板领域规则：规范化名称、同类目下属性名唯一。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public final class AttributeTemplateDomainService {

    private AttributeTemplateDomainService() {
    }

    /** 属性名非空并 trim，作为领域边界最终防线。 */
    public static String normalizeName(String name) {
        if (name == null || name.isBlank()) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
        return name.trim();
    }

    /** 同一类目下已存在同名属性时拒绝。 */
    public static void assertNameAvailable(boolean nameExists) {
        if (nameExists) {
            throw new BizException(ProductServiceErrorCode.CONFLICT);
        }
    }

    /** 所属类目必须存在。 */
    public static void assertCategoryExists(boolean categoryExists) {
        if (!categoryExists) {
            throw new BizException(ProductServiceErrorCode.CATEGORY_NOT_FOUND);
        }
    }
}
