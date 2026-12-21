package com.xingyun.training.product.application.facade.domain.impl;

import com.xingyun.training.product.application.facade.domain.AttributeTemplateDomainFacade;
import com.xingyun.training.product.domain.model.attribute.AttributeTemplate;
import com.xingyun.training.product.domain.repository.AttributeTemplateRepository;
import org.springframework.stereotype.Service;

import java.util.List;

/** 属性模板领域门面，按类目查询和保存模板。 */
@Service
public class AttributeTemplateDomainFacadeImpl implements AttributeTemplateDomainFacade {

    private final AttributeTemplateRepository attributeTemplateRepository;

    public AttributeTemplateDomainFacadeImpl(AttributeTemplateRepository attributeTemplateRepository) {
        this.attributeTemplateRepository = attributeTemplateRepository;
    }

    @Override
    public AttributeTemplate create(AttributeTemplate template) {
        return attributeTemplateRepository.save(template);
    }

    @Override
    public List<AttributeTemplate> listByCategoryId(Long categoryId) {
        return attributeTemplateRepository.listByCategoryId(categoryId);
    }

    @Override
    public boolean existsByCategoryIdAndName(Long categoryId, String name) {
        return attributeTemplateRepository.existsByCategoryIdAndName(categoryId, name);
    }
}
