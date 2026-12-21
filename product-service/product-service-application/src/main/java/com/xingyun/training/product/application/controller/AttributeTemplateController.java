package com.xingyun.training.product.application.controller;

import com.xingyun.training.product.application.converter.AttributeTemplateRequestConverter;
import com.xingyun.training.product.application.converter.AttributeTemplateVOConverter;
import com.xingyun.training.product.application.domain.request.attribute.AttributeTemplateCreateRequestVO;
import com.xingyun.training.product.application.domain.response.attribute.AttributeTemplateResponseVO;
import com.xingyun.training.product.client.facade.ProductFacade;
import com.xingyun.training.product.client.response.AttributeTemplateResponse;
import com.xingyun.training.product.common.api.ApiResponse;
import com.xingyun.training.product.common.domain.constants.ProductApiConstants;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 模板 HTTP 入口仅负责路由、VO 校验和转换，通过商品门面访问用例，不直接操作仓储。 */
@Tag(name = "属性模板接口", description = "类目属性模板管理：新增模板、查询全部或指定类目的模板")
@RestController
@RequestMapping(ProductApiConstants.ATTRIBUTE_TEMPLATE_BASE)
public class AttributeTemplateController {
    private final ProductFacade productFacade;

    public AttributeTemplateController(ProductFacade productFacade) {
        this.productFacade = productFacade;
    }

    /** 创建模板，SELLER 权限在 Cmd 检查，所属类目只要求存在。 */
    @Operation(summary = "新增属性模板", description = "需携带SELLER角色的Bearer Token，买家无权创建。"
            + "类目必须存在，不额外要求启用；同类目属性名去首尾空格后不能重复。"
            + "options未传默认空列表，skuDimension和required未传默认false。")
    @PostMapping
    public ApiResponse<AttributeTemplateResponseVO> create(
            @Valid @RequestBody AttributeTemplateCreateRequestVO vo) {
        ApiResponse<AttributeTemplateResponse> response = productFacade.createAttributeTemplate(
                AttributeTemplateRequestConverter.INSTANCE.toRequest(vo));
        // 与类目入口一致：只转换 data，保留门面的响应码与消息。
        return new ApiResponse<>(response.getCode(), response.getMessage(),
                AttributeTemplateVOConverter.INSTANCE.toVO(response.getData()));
    }

    /** 查询模板，买家/卖家登录后均可读；无匹配模板返回空列表。 */
    @Operation(summary = "查询属性模板列表", description = "需携带Bearer Token，买家和卖家均可查询。"
            + "不传categoryId查询全部，传正整数按类目精确筛选；按id升序，无匹配返回空列表。")
    @GetMapping
    public ApiResponse<List<AttributeTemplateResponseVO>> list(
            @Parameter(description = "可选所属类目编号；传入时必须为正整数")
            @RequestParam(name = "categoryId", required = false) Long categoryId) {
        ApiResponse<List<AttributeTemplateResponse>> response = productFacade.listAttributeTemplates(categoryId);
        return new ApiResponse<>(response.getCode(), response.getMessage(),
                AttributeTemplateVOConverter.INSTANCE.toVOList(response.getData()));
    }
}
