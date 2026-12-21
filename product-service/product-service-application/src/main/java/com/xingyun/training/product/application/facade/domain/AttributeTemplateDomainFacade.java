package com.xingyun.training.product.application.facade.domain;

import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;

import java.util.List;

/**
 * <p> @description 属性模板领域门面。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public interface AttributeTemplateDomainFacade {

    /** 新增属性模板（同类目属性名不重）。 */
    AttributeTemplate create(AttributeTemplate template);

    /** 按类目查询属性模板列表。 */
    List<AttributeTemplate> listByCategoryId(Long categoryId);
}
