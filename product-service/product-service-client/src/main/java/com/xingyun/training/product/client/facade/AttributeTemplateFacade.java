package com.xingyun.training.product.client.facade;

import com.xingyun.training.product.client.domain.request.attribute.AttributeTemplateCreateRequest;
import com.xingyun.training.product.client.domain.response.attribute.AttributeTemplateResponse;
import com.xingyun.training.product.common.domain.constants.PageConstants;
import com.xingyun.training.product.common.domain.constants.ProductApiConstants;
import com.xingyun.training.product.common.domain.response.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * <p> @description 属性模板对外 HTTP 与 Feign 契约。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
@FeignClient(name = "product-service", contextId = "attributeTemplateFacade")
public interface AttributeTemplateFacade {

    /** 新增属性模板。 */
    @PostMapping(ProductApiConstants.ATTRIBUTE_TEMPLATES)
    ApiResponse<AttributeTemplateResponse> createAttributeTemplate(@RequestBody AttributeTemplateCreateRequest request);

    /** 按类目查询属性模板。 */
    @GetMapping(ProductApiConstants.ATTRIBUTE_TEMPLATES)
    ApiResponse<List<AttributeTemplateResponse>> listAttributeTemplates(@RequestParam(name = PageConstants.PARAM_CATEGORY_ID, required = false) Long categoryId);
}
