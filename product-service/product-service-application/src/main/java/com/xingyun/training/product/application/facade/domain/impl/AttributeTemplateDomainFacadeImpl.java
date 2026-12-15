package com.xingyun.training.product.application.facade.domain.impl;

import com.xingyun.training.product.application.facade.domain.AttributeTemplateDomainFacade;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.attribute.repository.AttributeTemplateRepository;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import com.xingyun.training.product.domain.service.AttributeTemplateDomainService;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Objects;

/**
 * <p> @description 属性池领域门面：属性聚合的原子能力，名称唯一规则委托领域服务。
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

    /**
     * 创建属性：属性池内名称唯一，skuDimension 缺省 false。
     */
    @Override
    public AttributeTemplate create(AttributeTemplate template) {
        if (template == null || template.getName() == null || template.getName().isBlank()) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
        AttributeTemplateDomainService.checkNameUnique(
                attributeTemplateRepository.existsName(template.getName(), null));
        AttributeTemplateDomainService.fillDefaults(template);
        return attributeTemplateRepository.save(template);
    }

    /**
     * 按 id 查询属性，不存在抛通用资源不存在（属性池无专属错误码，D14 已删除 4006）。
     */
    @Override
    public AttributeTemplate getById(Long id) {
        if (id == null) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
        return attributeTemplateRepository.findById(id)
                .orElseThrow(() -> new BizException(ProductServiceErrorCode.NOT_FOUND));
    }

    /**
     * 按 id 集合批量查询：空集合直接返回，不产生无效 IN 查询。
     */
    @Override
    public List<AttributeTemplate> findByIds(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        List<Long> validIds = ids.stream().filter(Objects::nonNull).distinct().toList();
        if (validIds.isEmpty()) {
            return List.of();
        }
        return attributeTemplateRepository.findByIds(validIds);
    }

    /**
     * 属性池列表：keyword 为空（含空白串）返回全部，否则去空格后模糊匹配。
     */
    @Override
    public List<AttributeTemplate> list(String keyword) {
        String normalized = keyword == null || keyword.isBlank() ? null : keyword.trim();
        return attributeTemplateRepository.list(normalized);
    }
}
