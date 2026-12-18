package com.xingyun.training.product.domain.service;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;

/**
 * <p> @description 属性模板领域规则：同一类目下属性名唯一。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public final class AttributeTemplateDomainService {

    private AttributeTemplateDomainService() {
    }

    /** 同一类目下已存在同名属性时拒绝。 */
    public static void assertNameAvailable(boolean nameExists) {
        if (nameExists) {
            throw new BizException(ErrorCode.CONFLICT, "同一类目下属性名重复");
        }
    }

    /** 所属类目必须存在。 */
    public static void assertCategoryExists(boolean categoryExists) {
        if (!categoryExists) {
            throw new BizException(ErrorCode.CATEGORY_NOT_FOUND);
        }
    }
}
