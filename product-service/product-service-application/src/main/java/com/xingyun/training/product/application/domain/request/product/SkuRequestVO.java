package com.xingyun.training.product.application.domain.request.product;

import com.xingyun.training.product.common.domain.constants.ProductConstants;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 发布时内嵌的规格 VO，与客户端 Request 和领域实体分离。 */
@Data
@Schema(description = "发布商品的规格参数")
public class SkuRequestVO {
    /** 规格只检查长度，既不解析也不自动生成组合。 */
    @Size(max = ProductConstants.MAX_SPEC_LENGTH, message = "规格描述过长")
    @Schema(description = "可选规格描述，最多128字符，原样保存", example = "红色/M")
    private String spec;

    /** 使用整数分，零价允许，小数和溢出由 JSON 绑定拒绝。 */
    @NotNull(message = "价格不能为空")
    @Min(value = 0, message = "价格不能为负")
    @Schema(description = "非负整数分价格", example = "9900")
    private Long price;

    /** 零库存同样允许，不在发布时扣减。 */
    @NotNull(message = "库存不能为空")
    @Min(value = 0, message = "库存不能为负")
    @Schema(description = "非负整数库存", example = "10")
    private Integer stock;

    /** null 传给已有领域逻辑默认启用；领域层严格解释0/1。 */
    @Schema(description = "1启用、0禁用；未传或null默认启用", example = "1")
    private Integer status;
}
