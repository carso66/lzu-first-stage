package com.xingyun.training.pay.application.domain.response.order;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 订单商品项快照的 HTTP 响应 VO。
 */
@Data
@Schema(description = "订单商品项快照")
public class OrderItemResponseVO {

    /** 商品 SKU 编号。 */
    @Schema(description = "商品 SKU 编号")
    private Long skuId;

    /** 下单时的商品名称快照。 */
    @Schema(description = "下单时的商品名称快照")
    private String productName;

    /** 下单时的商品单价快照，单位：分。 */
    @Schema(description = "下单时的单价快照，单位：分")
    private Long price;

    /** 购买数量。 */
    @Schema(description = "购买数量")
    private Integer quantity;

    /** 该明细小计，单位：分。 */
    @Schema(description = "该明细小计 = 单价 × 数量，单位：分")
    private Long amount;
}
