package com.xingyun.training.pay.application.domain.response.order;

import lombok.Data;

/**
 * <p> @description 订单明细的商品快照与成交金额。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
@Data
public class OrderItemResponseVO {
    /** 商品规格 ID */
    private Long skuId;
    /** 下单时的商品名称 */
    private String productName;
    /** 成交单价，单位为分 */
    private Long price;
    /** 购买数量 */
    private Integer quantity;
    /** 明细小计，单位为分 */
    private Long amount;
}
