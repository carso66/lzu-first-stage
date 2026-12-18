package com.xingyun.training.product.application.facade.domain;

import com.xingyun.training.product.domain.model.attribute.AttributeTemplate;
import java.util.List;

/** 协调属性模板规则与模板仓储。 */
public interface AttributeTemplateDomainFacade {
    List<AttributeTemplate> list(Long categoryId);

    AttributeTemplate save(AttributeTemplate template);
}
