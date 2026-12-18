package com.xingyun.training.product.domain.service;

/** 属性模板领域规则，具体校验在第 9 步实现。 */
public final class AttributeTemplateDomainService {

    private AttributeTemplateDomainService() {
    }

    /** 同一类目下已有同名属性时拒绝创建。 */
    public static void assertNameUnique(boolean exists) {
        throw new UnsupportedOperationException("TODO: 校验同类目属性重名");
    }
}
