package com.xingyun.training.product.application.facade.domain.impl;

import com.xingyun.training.product.application.facade.domain.AttributeTemplateDomainFacade;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.domain.aggregate.attribute.repository.AttributeTemplateRepository;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import org.springframework.stereotype.Service;

import java.util.List;

/** 模板领域门面仅依赖本聚合仓储；跨聚合的类目加载由 Cmd 负责。 */
@Service
public class AttributeTemplateDomainFacadeImpl implements AttributeTemplateDomainFacade {
    private final AttributeTemplateRepository attributeTemplateRepository;

    public AttributeTemplateDomainFacadeImpl(AttributeTemplateRepository attributeTemplateRepository) {
        this.attributeTemplateRepository = attributeTemplateRepository;
    }

    /** 规范化后的同类目名称冲突报 409；数据库唯一索引仍保留用于兜底并发竞争。 */
    @Override
    public AttributeTemplate create(AttributeTemplate template) {
        if (template == null || template.getId() != null) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        if (attributeTemplateRepository.existsByCategoryIdAndName(template.getCategoryId(), template.getName())) {
            throw new BizException(ErrorCode.CONFLICT);
        }
        // 不捕获后伪装保存成功；重复键或其他持久化错误继续交由外层统一处理。
        return attributeTemplateRepository.save(template);
    }

    /** 不额外查询类目：不存在的类目或没有模板时，仓储自然返回空列表。 */
    @Override
    public List<AttributeTemplate> listByCategoryId(Long categoryId) {
        return attributeTemplateRepository.listByCategoryId(categoryId);
    }
}
