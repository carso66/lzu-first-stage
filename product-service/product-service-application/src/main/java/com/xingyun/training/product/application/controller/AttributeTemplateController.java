package com.xingyun.training.product.application.controller;

import com.xingyun.training.product.application.converter.AttributeTemplateRequestConverter;
import com.xingyun.training.product.application.converter.AttributeTemplateVOConverter;
import com.xingyun.training.product.application.domain.request.attribute.AttributeTemplateCreateRequestVO;
import com.xingyun.training.product.application.domain.response.attribute.AttributeTemplateVO;
import com.xingyun.training.product.client.facade.ProductFacade;
import com.xingyun.training.product.client.response.AttributeTemplateResponse;
import com.xingyun.training.product.common.api.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@Tag(name = "属性模板接口", description = "类目属性模板新增与列表")
@RestController
@RequestMapping("/api/attribute-templates")
public class AttributeTemplateController {

    private final ProductFacade productFacade;

    public AttributeTemplateController(ProductFacade productFacade) {
        this.productFacade = productFacade;
    }

    /** 新增属性模板。 */
    @Operation(summary = "新增属性模板", description = "所属类目须存在，同类目下属性名唯一")
    @PostMapping
    public ApiResponse<AttributeTemplateVO> create(@Valid @RequestBody AttributeTemplateCreateRequestVO vo) {
        ApiResponse<AttributeTemplateResponse> response = productFacade.createAttributeTemplate(
                AttributeTemplateRequestConverter.INSTANCE.toRequest(vo));
        return ApiResponse.success(AttributeTemplateVOConverter.INSTANCE.toVO(response.getData()));
    }

    /** 属性模板列表（可按类目筛选）。 */
    @Operation(summary = "查询属性模板列表", description = "可按 categoryId 筛选")
    @GetMapping
    public ApiResponse<List<AttributeTemplateVO>> list(
            @RequestParam(name = "categoryId", required = false) Long categoryId) {
        ApiResponse<List<AttributeTemplateResponse>> response = productFacade.listAttributeTemplates(categoryId);
        List<AttributeTemplateVO> data = response.getData() == null ? null
                : response.getData().stream().map(AttributeTemplateVOConverter.INSTANCE::toVO).toList();
        return ApiResponse.success(data);
    }
}
