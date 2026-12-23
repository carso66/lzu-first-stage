package com.xingyun.training.pay.common.domain.dto.order;

import lombok.Data;

/**
 * <p> @description 订单明细公共数据。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
@Data
public class OrderItemDTO {

    /** 商品规格 ID */
    private Long skuId;
    /** 下单时的商品名称快照 */
    private String productName;
    /** 下单时的成交单价，单位分 */
    private Long price;
    /** 购买数量 */
    private Integer quantity;
    /** 明细小计，单位分 */
    private Long amount;
}
