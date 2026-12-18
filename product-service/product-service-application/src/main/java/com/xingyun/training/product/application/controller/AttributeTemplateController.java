package com.xingyun.training.product.application.controller;

import com.xingyun.training.product.client.facade.ProductFacade;
import com.xingyun.training.product.client.request.AttributeTemplateCreateRequest;
import com.xingyun.training.product.client.response.AttributeTemplateResponse;
import com.xingyun.training.product.common.api.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * <p> @description 属性模板 HTTP 控制器。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@RestController
@RequestMapping("/api/attribute-templates")
public class AttributeTemplateController {

    private final ProductFacade productFacade;

    public AttributeTemplateController(ProductFacade productFacade) {
        this.productFacade = productFacade;
    }

    /** 新增属性模板。 */
    @PostMapping
    public ApiResponse<AttributeTemplateResponse> create(@Valid @RequestBody AttributeTemplateCreateRequest request) {
        return productFacade.createAttributeTemplate(request);
    }

    /** 属性模板列表（可按类目筛选）。 */
    @GetMapping
    public ApiResponse<List<AttributeTemplateResponse>> list(
            @RequestParam(name = "categoryId", required = false) Long categoryId) {
        return productFacade.listAttributeTemplates(categoryId);
    }
}
