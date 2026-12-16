package com.xingyun.training.product.application.controller;

import com.xingyun.training.product.application.converter.AttributeTemplateRequestConverter;
import com.xingyun.training.product.application.converter.AttributeTemplateVOConverter;
import com.xingyun.training.product.application.domain.request.attribute.AttributeTemplateCreateRequestVO;
import com.xingyun.training.product.application.domain.request.attribute.AttributeTemplateListRequestVO;
import com.xingyun.training.product.application.domain.response.attribute.AttributeTemplateResponseVO;
import com.xingyun.training.product.client.facade.ProductFacade;
import com.xingyun.training.product.client.response.AttributeTemplateResponse;
import com.xingyun.training.product.common.domain.response.ApiResponse;
import com.xingyun.training.product.common.util.ResponseUtil;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * <p> @description 属性池 HTTP 控制器：只做路由与 VO 转换。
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

    /**
     * 新增属性（属性池内名称唯一）。
     */
    @PostMapping("/create")
    public ApiResponse<AttributeTemplateResponseVO> create(
            @Valid @RequestBody AttributeTemplateCreateRequestVO vo) {
        return ResponseUtil.success(AttributeTemplateVOConverter.INSTANCE.toVO(
                productFacade.createAttributeTemplate(
                        AttributeTemplateRequestConverter.INSTANCE.toRequest(vo)).getData()));
    }

    /**
     * 属性池列表。
     */
    @PostMapping("/list")
    public ApiResponse<List<AttributeTemplateResponseVO>> list(
            @Valid @RequestBody AttributeTemplateListRequestVO vo) {
        List<AttributeTemplateResponse> data =
                productFacade.listAttributeTemplates(AttributeTemplateRequestConverter.INSTANCE.toRequest(vo)).getData();
        List<AttributeTemplateResponseVO> list = data == null
                ? List.of()
                : data.stream().map(AttributeTemplateVOConverter.INSTANCE::toVO).toList();
        return ResponseUtil.success(list);
    }
}
