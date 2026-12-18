package com.xingyun.training.product.application.facade.domain;

import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;

import java.util.List;

/**
 * <p> @description 属性模板聚合的领域门面。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
public interface AttributeTemplateDomainFacade {

    /** 新增属性模板，返回已回填主键的模板。 */
    AttributeTemplate create(AttributeTemplate template);

    /** 获取属性模板，省略类目 ID 时返回全部模板。 */
    List<AttributeTemplate> list(Long categoryId);
}
