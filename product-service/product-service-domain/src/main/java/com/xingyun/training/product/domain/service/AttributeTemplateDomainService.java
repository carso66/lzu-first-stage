package com.xingyun.training.product.domain.service;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.domain.repository.AttributeTemplateRepository;

/** 属性模板名称在同一个类目内必须唯一。 */
public final class AttributeTemplateDomainService {
    private AttributeTemplateDomainService() {
    }

    /** 检查这个类目里是否已有同名属性。 */
    public static void checkNameAvailable(Long categoryId, String name, AttributeTemplateRepository repository) {
        if (repository.existsByCategoryIdAndName(categoryId, name)) {
            throw new BizException(ErrorCode.CONFLICT, "同一类目下已有同名属性模板");
        }
    }
}
