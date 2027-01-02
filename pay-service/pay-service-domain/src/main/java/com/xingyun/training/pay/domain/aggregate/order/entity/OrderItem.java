package com.xingyun.training.pay.domain.aggregate.order.entity;

import com.xingyun.training.pay.domain.aggregate.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * <p> @description 订单明细实体。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Data
@EqualsAndHashCode(callSuper = true)
public class OrderItem extends BaseEntity {
    private String orderNo;
    private Long skuId;
    private String productName;
    private Long price;
    private Integer quantity;
    private Long amount;
}
