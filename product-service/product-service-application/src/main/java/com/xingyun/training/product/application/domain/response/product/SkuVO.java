package com.xingyun.training.product.application.domain.response.product;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/** 商品详情内嵌的规格 VO，不直接返回内部 DTO 或复用独立 SKU 接口响应。 */
@Data
@Schema(description = "商品内嵌规格")
public class SkuVO {
    /** 真实规格编号。 */
    private Long id;
    /** 所属商品编号。 */
    private Long productId;
    /** 可选规格描述，保持原值。 */
    private String spec;
    /** 整数分价格。 */
    private Long price;
    /** 当前库存。 */
    private Integer stock;
    /** 规格自身启停状态，不代表商品已上架或当前可售。 */
    @Schema(description = "SKU自身状态：1启用、0禁用")
    private Integer status;
}
