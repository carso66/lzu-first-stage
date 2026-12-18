package com.xingyun.training.product.domain.service;

import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;

import java.util.List;

/**
 * <p> @description 属性模板领域规则（同类目属性名不重）。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public final class AttributeTemplateDomainService {

    private AttributeTemplateDomainService() {
    }

    /** 同类目属性名不重：同 categoryId 下 name 已存在抛 CONFLICT(409)。 */
    public static void assertNameUnique(List<AttributeTemplate> templates, String name) {
        if (templates == null || name == null) {
            return;
        }
        boolean exists = templates.stream().anyMatch(t -> name.equals(t.getName()));
        if (exists) {
            throw new BizException(ProductServiceErrorCode.CONFLICT);
        }
    }
}
