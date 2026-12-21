package com.xingyun.training.product.application.facade.query.impl;

import com.xingyun.training.product.application.converter.AttributeTemplateConverter;
import com.xingyun.training.product.application.facade.domain.AttributeTemplateDomainFacade;
import com.xingyun.training.product.application.facade.query.AttributeTemplateQueryFacade;
import com.xingyun.training.product.client.response.AttributeTemplateResponse;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import org.springframework.stereotype.Service;

import java.util.List;

/** 模板列表只校验可选筛选条件、读取一次并转换，不逐条加载类目或限制卖家角色。 */
@Service
public class AttributeTemplateQueryFacadeImpl implements AttributeTemplateQueryFacade {
    private final AttributeTemplateDomainFacade attributeTemplateDomainFacade;

    public AttributeTemplateQueryFacadeImpl(AttributeTemplateDomainFacade attributeTemplateDomainFacade) {
        this.attributeTemplateDomainFacade = attributeTemplateDomainFacade;
    }

    /** 顺序由仓储契约保证，不在应用层补排序而掩盖数据库缺少 ORDER BY。 */
    @Override
    public List<AttributeTemplateResponse> list(Long categoryId) {
        if (categoryId != null && categoryId <= 0) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        return AttributeTemplateConverter.INSTANCE.toResponses(
                attributeTemplateDomainFacade.listByCategoryId(categoryId));
    }
}
