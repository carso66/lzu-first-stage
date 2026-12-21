package com.xingyun.training.product.application.controller;

import com.xingyun.training.product.application.converter.ProductRequestConverter;
import com.xingyun.training.product.application.converter.ProductVOConverter;
import com.xingyun.training.product.application.domain.request.product.StockDeductRequestVO;
import com.xingyun.training.product.application.domain.response.product.SkuResponseVO;
import com.xingyun.training.product.client.facade.ProductFacade;
import com.xingyun.training.product.client.response.SkuResponse;
import com.xingyun.training.product.common.api.ApiResponse;
import com.xingyun.training.product.common.domain.constants.ProductApiConstants;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 内部SKU的HTTP入口，仅绑定、转换并转交client门面；不越层访问领域、仓储或用户服务。
 *
 * @author 训练项目组
 * @date 2026-12-21
 */
@Tag(name = "内部SKU接口", description = "交易侧SKU查询与条件扣库存")
@RestController
@RequestMapping(ProductApiConstants.INTERNAL_SKU_BASE)
public class InternalSkuController {
    /** 复用已审阅应用链，不在Controller重复可售性或事务规则。 */
    private final ProductFacade productFacade;

    /** 构造注入对外门面，不引用Cmd、domain或Repository。 */
    public InternalSkuController(ProductFacade productFacade) {
        this.productFacade = productFacade;
    }

    /**
     * 查询目标SKU，转换独立响应VO并保留门面信封。
     *
     * @param skuId 正整数SKU编号
     * @return 包含SKU启停、商品上下架和当前可售性的响应
     */
    @Operation(summary = "查询内部SKU", description = "需有效Bearer Token，买家和卖家均可调用，不另查实时卖家身份。"
            + "无需请求体，正常草稿/下架/禁用/零库存SKU也返回详情；status为SKU自身0/1，"
            + "productStatus为DRAFT/ON/OFF，sellable仅表示当前商品ON、SKU启用且库存大于零。"
            + "查询不预占库存，不保证指定数量足够；未登录401，非法编号400，SKU不存在404（4201），关系损坏500。")
    @GetMapping(ProductApiConstants.SKU_ID_PATH)
    public ApiResponse<SkuResponseVO> getSku(
            @Parameter(description = "正整数SKU编号") @PathVariable("skuId") Long skuId) {
        ApiResponse<SkuResponse> response = productFacade.getSku(skuId);
        return new ApiResponse<>(response.getCode(), response.getMessage(),
                ProductVOConverter.INSTANCE.toSkuResponseVO(response.getData()));
    }

    /**
     * 扣减请求独立VO转client Request，返回门面原信封，不把失败改写成成功false。
     *
     * @param skuId 正整数SKU编号
     * @param vo 必填JSON，quantity为正整数
     * @return 成功HTTP200且data=true；失败由全局异常处理器映射
     */
    @Operation(summary = "扣减SKU库存", description = "需有效Bearer Token，买家和卖家均可调用，不要求商品属于本人。"
            + "JSON quantity必填且为正整数；商品ON且SKU启用时尝试条件扣减。"
            + "成功200且data=true，未登录401，非法输入400，商品未上架或SKU禁用403，"
            + "SKU不存在404（4201），库存不足/竞争失败409（4202）。失败不部分扣减，"
            + "本接口没有幂等键，重复合法请求会再次扣减，不能盲目自动重试。")
    @PostMapping(ProductApiConstants.SKU_DEDUCT_PATH)
    public ApiResponse<Boolean> deductStock(
            @Parameter(description = "正整数SKU编号") @PathVariable("skuId") Long skuId,
            @Valid @RequestBody StockDeductRequestVO vo) {
        return productFacade.deductStock(skuId, ProductRequestConverter.INSTANCE.toStockDeductRequest(vo));
    }
}
