package com.xingyun.training.pay.domain.aggregate.order.root;

import com.xingyun.training.pay.domain.aggregate.BaseEntity;
import com.xingyun.training.pay.domain.aggregate.order.entity.OrderInfo;
import com.xingyun.training.pay.domain.aggregate.order.entity.OrderItem;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.ArrayList;
import java.util.List;

/**
 * <p> @description 订单聚合根，组合订单信息与明细快照。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
@Data
@EqualsAndHashCode(callSuper = true)
public class Order extends BaseEntity {

    /** 订单信息实体 */
    private OrderInfo orderInfo = new OrderInfo();
    /** 订单内的明细快照，空清单使用空集合 */
    private List<OrderItem> items = new ArrayList<>();
}
