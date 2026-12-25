package com.xingyun.training.pay.domain.model.order;

import com.xingyun.training.pay.common.model.OrderStatus;
import com.xingyun.training.pay.domain.model.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * <p> @description 订单聚合根：订单主 + 明细 + 状态。
 * <p> W3 本轮第 1 步补充原有字段和状态方法的说明，明确总额来自明细小计。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Data
@EqualsAndHashCode(callSuper = true)
public class Order extends BaseEntity {
    /** 订单号 */
    private String orderNo;
    /** 买家 ID */
    private Long buyerId;
    /** 订单状态 */
    private OrderStatus status;
    /** 所有明细小计之和（分） */
    private Long amount;
    /** 订单内的商品明细快照 */
    private List<OrderItem> items;

    /**
     * 将订单标记为已支付。调用方负责校验状态流转条件。
     */
    public void markPaid() {
        this.status = OrderStatus.PAID;
    }

    /**
     * 将订单标记为已取消。调用方负责校验状态流转条件。
     */
    public void cancel() {
        this.status = OrderStatus.CANCELLED;
    }
}
