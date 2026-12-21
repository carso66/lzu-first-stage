package com.xingyun.training.product.application.facade.domain.impl;

import com.xingyun.training.product.application.facade.domain.AttributeTemplateDomainFacade;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import com.xingyun.training.product.domain.aggregate.attribute.repository.AttributeTemplateRepository;
import com.xingyun.training.product.domain.aggregate.category.repository.CategoryRepository;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p> @description 属性模板领域门面实现。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Service
public class AttributeTemplateDomainFacadeImpl implements AttributeTemplateDomainFacade {

    private final AttributeTemplateRepository attributeTemplateRepository;
    private final CategoryRepository categoryRepository;

    public AttributeTemplateDomainFacadeImpl(AttributeTemplateRepository attributeTemplateRepository,
                                             CategoryRepository categoryRepository) {
        this.attributeTemplateRepository = attributeTemplateRepository;
        this.categoryRepository = categoryRepository;
    }

    @Override
    public AttributeTemplate create(AttributeTemplate template) {
        categoryRepository.findById(template.getCategoryId())
                .orElseThrow(() -> new BizException(ProductServiceErrorCode.CATEGORY_NOT_FOUND));
        if (attributeTemplateRepository.existsByName(template.getCategoryId(), template.getName(), null)) {
            throw new BizException(ProductServiceErrorCode.CONFLICT);
        }
        return attributeTemplateRepository.save(template);
    }

    @Override
    public List<AttributeTemplate> listByCategoryId(Long categoryId) {
        return attributeTemplateRepository.listByCategoryId(categoryId);
    }
}
