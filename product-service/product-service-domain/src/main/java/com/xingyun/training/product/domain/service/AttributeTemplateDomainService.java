package com.xingyun.training.product.domain.service;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;

/** 属性模板领域规则。 */
public final class AttributeTemplateDomainService {

    private AttributeTemplateDomainService() {
    }

    /** 同一类目下已有同名属性时拒绝创建。 */
    public static void assertNameUnique(boolean exists) {
        if (exists) {
            throw new BizException(ErrorCode.CONFLICT, "同一类目下已存在同名属性");
        }
    }
}
