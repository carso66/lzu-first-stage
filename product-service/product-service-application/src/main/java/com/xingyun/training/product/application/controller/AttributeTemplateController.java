package com.xingyun.training.product.application.controller;

import com.xingyun.training.product.application.converter.AttributeTemplateRequestConverter;
import com.xingyun.training.product.application.converter.AttributeTemplateVOConverter;
import com.xingyun.training.product.application.domain.request.attribute.AttributeTemplateCreateRequestVO;
import com.xingyun.training.product.application.domain.response.attribute.AttributeTemplateResponseVO;
import com.xingyun.training.product.client.facade.AttributeTemplateFacade;
import com.xingyun.training.product.common.domain.constants.PageConstants;
import com.xingyun.training.product.common.domain.constants.ProductApiConstants;
import com.xingyun.training.product.common.domain.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * <p> @description 属性模板 HTTP 入口。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
@Tag(name = "属性模板接口")
@RestController
@RequiredArgsConstructor
public class AttributeTemplateController {

    private final AttributeTemplateFacade facade;

    /** 新增属性模板。 */
    @Operation(summary = "新增属性模板")
    @PostMapping(ProductApiConstants.ATTRIBUTE_TEMPLATES)
    public ApiResponse<AttributeTemplateResponseVO> createAttributeTemplate(@Valid @RequestBody AttributeTemplateCreateRequestVO vo) {
        var response = facade.createAttributeTemplate(AttributeTemplateRequestConverter.INSTANCE.toRequest(vo));
        return AttributeTemplateVOConverter.INSTANCE.toResponse(response);
    }

    /** 按类目查询属性模板。 */
    @Operation(summary = "按类目查询属性模板")
    @GetMapping(ProductApiConstants.ATTRIBUTE_TEMPLATES)
    public ApiResponse<List<AttributeTemplateResponseVO>> listAttributeTemplates(@RequestParam(name = PageConstants.PARAM_CATEGORY_ID, required = false) Long categoryId) {
        var response = facade.listAttributeTemplates(categoryId);
        return AttributeTemplateVOConverter.INSTANCE.toListResponse(response);
    }
}
