package com.xingyun.training.product.application.facade.domain;

import com.xingyun.training.product.domain.model.attribute.AttributeTemplate;

import java.util.List;

/** 属性模板领域门面。 */
public interface AttributeTemplateDomainFacade {

    /** 保存属性模板。 */
    AttributeTemplate create(AttributeTemplate template);

    /** 查询指定类目的模板，categoryId 为 null 时查询全部模板。 */
    List<AttributeTemplate> listByCategoryId(Long categoryId);

    /** 检查同一类目下是否已有同名属性。 */
    boolean existsByCategoryIdAndName(Long categoryId, String name);
}
