package com.xingyun.training.product.domain.service;

import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;

/**
 * <p> @description 属性模板的领域规则。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
public final class AttributeTemplateDomainService {

    private AttributeTemplateDomainService() {
    }

    /** 校验同一类目下没有同名属性模板。 */
    public static void assertNameAvailable(boolean nameExists) {
        if (nameExists) {
            throw new BizException(ProductServiceErrorCode.CONFLICT);
        }
    }
}
