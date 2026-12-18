package com.xingyun.training.product.application.facade.domain.impl;

import com.xingyun.training.product.application.facade.domain.AttributeTemplateDomainFacade;
import com.xingyun.training.product.domain.model.attribute.AttributeTemplate;
import com.xingyun.training.product.domain.repository.AttributeTemplateRepository;
import com.xingyun.training.product.domain.service.AttributeTemplateDomainService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/** 查询属性规则，在保存前检查同类目下的名称。 */
@Service
@RequiredArgsConstructor
public class AttributeTemplateDomainFacadeImpl implements AttributeTemplateDomainFacade {
    private final AttributeTemplateRepository repository;

    @Override
    public List<AttributeTemplate> list(Long categoryId) {
        return categoryId == null ? repository.findAll() : repository.listByCategoryId(categoryId);
    }

    @Override
    public AttributeTemplate save(AttributeTemplate template) {
        AttributeTemplateDomainService.checkNameAvailable(template.getCategoryId(), template.getName(), repository);
        return repository.save(template);
    }
}
