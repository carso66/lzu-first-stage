package com.xingyun.training.product.application.facade.impl.attribute;

import com.xingyun.training.product.application.facade.cmd.AttributeTemplateCmdFacade;
import com.xingyun.training.product.application.facade.query.AttributeTemplateQueryFacade;
import com.xingyun.training.product.client.domain.request.attribute.AttributeTemplateCreateRequest;
import com.xingyun.training.product.client.domain.response.attribute.AttributeTemplateResponse;
import com.xingyun.training.product.client.facade.AttributeTemplateFacade;
import com.xingyun.training.product.common.domain.response.ApiResponse;
import com.xingyun.training.product.common.util.ResponseUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p> @description 属性模板契约实现，委托给读写门面。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
@Service
@RequiredArgsConstructor
public class AttributeTemplateFacadeImpl implements AttributeTemplateFacade {

    private final AttributeTemplateCmdFacade cmdFacade;
    private final AttributeTemplateQueryFacade queryFacade;

    /** 新增属性模板。 */
    @Override
    public ApiResponse<AttributeTemplateResponse> createAttributeTemplate(AttributeTemplateCreateRequest request) {
        return ResponseUtil.success(cmdFacade.createAttributeTemplate(request));
    }

    /** 按类目查询属性模板。 */
    @Override
    public ApiResponse<List<AttributeTemplateResponse>> listAttributeTemplates(Long categoryId) {
        return ResponseUtil.success(queryFacade.listAttributeTemplates(categoryId));
    }
}
