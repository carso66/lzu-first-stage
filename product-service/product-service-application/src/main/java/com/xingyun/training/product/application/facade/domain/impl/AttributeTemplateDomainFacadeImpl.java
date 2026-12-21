package com.xingyun.training.product.application.facade.domain.impl;

import com.xingyun.training.product.application.facade.domain.AttributeTemplateDomainFacade;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.attribute.repository.AttributeTemplateRepository;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import com.xingyun.training.product.domain.service.AttributeTemplateDomainService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p> @description 属性模板领域门面实现：处理单聚合查重与查询。
 *
 * @author : 李松岩
 * @date : 2026-12-17
 **/
@Service
@RequiredArgsConstructor
public class AttributeTemplateDomainFacadeImpl implements AttributeTemplateDomainFacade {

    private final AttributeTemplateRepository attributeTemplateRepository;

    /** 新增属性模板，校验同类目下属性名唯一后持久化。 */
    @Override
    public AttributeTemplate create(AttributeTemplate template) {
        if (template == null) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
        boolean nameExists = attributeTemplateRepository.existsByCategoryIdAndName(
                template.getCategoryId(), template.getName());
        AttributeTemplateDomainService.assertNameAvailable(nameExists);
        if (template.getSkuDimension() == null) {
            template.setSkuDimension(false);
        }
        if (template.getRequired() == null) {
            template.setRequired(false);
        }
        return attributeTemplateRepository.save(template);
    }

    /** 按类目查询属性模板，未指定类目时返回全部模板。 */
    @Override
    public List<AttributeTemplate> list(Long categoryId) {
        if (categoryId != null) {
            return attributeTemplateRepository.listByCategoryId(categoryId);
        }
        return attributeTemplateRepository.findAll();
    }
}
