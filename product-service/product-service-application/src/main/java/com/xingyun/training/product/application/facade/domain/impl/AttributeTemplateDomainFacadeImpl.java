package com.xingyun.training.product.application.facade.domain.impl;

import com.xingyun.training.product.application.facade.domain.AttributeTemplateDomainFacade;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.model.attribute.AttributeTemplate;
import com.xingyun.training.product.domain.repository.AttributeTemplateRepository;
import com.xingyun.training.product.domain.service.AttributeTemplateDomainService;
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

    public AttributeTemplateDomainFacadeImpl(AttributeTemplateRepository attributeTemplateRepository) {
        this.attributeTemplateRepository = attributeTemplateRepository;
    }

    /** 创建属性模板：先 trim 名称再查重和保存。 */
    @Override
    public AttributeTemplate create(Long categoryId, String name, List<String> options,
                                    Boolean skuDimension, Boolean required) {
        if (categoryId == null) {
            throw new BizException(ProductServiceErrorCode.CATEGORY_NOT_FOUND);
        }
        String normalizedName = AttributeTemplateDomainService.normalizeName(name);
        AttributeTemplateDomainService.assertNameAvailable(
                attributeTemplateRepository.existsByCategoryIdAndName(categoryId, normalizedName));
        AttributeTemplate template = new AttributeTemplate();
        template.setCategoryId(categoryId);
        template.setName(normalizedName);
        template.setOptions(options);
        template.setSkuDimension(Boolean.TRUE.equals(skuDimension));
        template.setRequired(Boolean.TRUE.equals(required));
        return attributeTemplateRepository.save(template);
    }

    /** 查询属性模板列表。 */
    @Override
    public List<AttributeTemplate> list(Long categoryId) {
        return categoryId == null
                ? attributeTemplateRepository.findAll()
                : attributeTemplateRepository.listByCategoryId(categoryId);
    }

    /** 按类目查询全部模板。 */
    @Override
    public List<AttributeTemplate> listByCategory(Long categoryId) {
        return attributeTemplateRepository.listByCategoryId(categoryId);
    }
}
