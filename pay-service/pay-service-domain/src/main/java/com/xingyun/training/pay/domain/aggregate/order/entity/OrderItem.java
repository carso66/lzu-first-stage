package com.xingyun.training.pay.domain.aggregate.order.entity;

import com.xingyun.training.pay.domain.model.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 订单明细实体：保存成交时商品快照及库存扣减追踪编号。
 *
 * @author 郭子杰
 * @date 2026-12-24
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class OrderItem extends BaseEntity {

    /** 购买的商品规格编号。 */
    private Long skuId;

    /** 下单时的商品名称快照，后续商品改名不影响此值。 */
    private String productName;

    /** 成交单价快照，单位分，取自商品服务。 */
    private Long price;

    /** 购买数量，必须为正整数。 */
    private Integer quantity;

    /** 明细金额，单位分，等于成交单价乘购买数量。 */
    private Long amount;

    /** 本条明细的稳定扣减编号，供幂等扣减、补偿及追踪使用。 */
    private String deductRequestId;
}
