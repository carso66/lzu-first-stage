package com.xingyun.training.pay.domain.aggregate.order.entity;

import com.xingyun.training.pay.domain.aggregate.BaseEntity;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * <p> @description 订单明细实体，固化成交时的商品快照。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
@Data
@EqualsAndHashCode(callSuper = true)
public class OrderItem extends BaseEntity {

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
