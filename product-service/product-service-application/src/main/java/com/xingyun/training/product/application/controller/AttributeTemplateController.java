package com.xingyun.training.product.application.controller;

import com.xingyun.training.product.client.facade.ProductFacade;
import com.xingyun.training.product.client.request.AttributeTemplateCreateRequest;
import com.xingyun.training.product.client.response.AttributeTemplateResponse;
import com.xingyun.training.product.common.domain.constants.ProductApiConstants;
import com.xingyun.training.product.common.domain.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * <p> @description 属性模板 HTTP 控制器。
 *
 * @author : 训练项目组
 * @date : 2026-12-18
 **/
@Tag(name = "属性模板接口", description = "属性模板新增与列表查询")
@RestController
public class AttributeTemplateController {

    private final ProductFacade productFacade;

    public AttributeTemplateController(ProductFacade productFacade) {
        this.productFacade = productFacade;
    }

    /** 新增属性模板。 */
    @Operation(summary = "新增属性模板", description = "需携带 Bearer Token；同一类目下属性名重复返回 409")
    @PostMapping(ProductApiConstants.ATTRIBUTE_TEMPLATE_BASE)
    public ApiResponse<AttributeTemplateResponse> createAttributeTemplate(
            @Valid @RequestBody AttributeTemplateCreateRequest request) {
        return productFacade.createAttributeTemplate(request);
    }

    /** 属性模板列表。 */
    @Operation(summary = "属性模板列表", description = "按类目 ID 查询属性模板列表")
    @GetMapping(ProductApiConstants.ATTRIBUTE_TEMPLATE_BASE)
    public ApiResponse<List<AttributeTemplateResponse>> listAttributeTemplates(
            @Parameter(description = "类目 ID（可选，不传查询全部）")
            @RequestParam(name = "categoryId", required = false) Long categoryId) {
        return productFacade.listAttributeTemplates(categoryId);
    }
}
