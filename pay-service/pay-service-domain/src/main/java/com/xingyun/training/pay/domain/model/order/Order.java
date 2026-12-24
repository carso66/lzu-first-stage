package com.xingyun.training.pay.domain.model.order;

import com.xingyun.training.pay.common.model.OrderStatus;
import com.xingyun.training.pay.domain.model.BaseEntity;
import com.xingyun.training.pay.domain.service.OrderDomainService;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * <p> @description 订单聚合根：订单主 + 明细 + 状态。
 *
 * 不变量：orderNo 非空且全局唯一；buyerId 为正；status 非空；
 * amount = Σ item.amount 且 ≥ 0；items 非空；状态只按状态机流转。
 * 金额单位统一为“分”（Long）。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Data
@EqualsAndHashCode(callSuper = true)
public class Order extends BaseEntity {
    /** 订单编号，格式 ORD + 32 位无横线 UUID。 */
    private String orderNo;
    /** 买家编号（来自当前登录买家，D01-A）。 */
    private Long buyerId;
    /** 订单状态，新建时为 CREATED。 */
    private OrderStatus status;
    /** 订单总金额（分）= Σ 明细 amount。 */
    private Long amount;
    /** 订单明细（快照），至少一条。 */
    private List<OrderItem> items;

    /**
     * 订单 CREATED → PAID，只能由 mock-success 成功触发。
     * 变更前先经过领域服务守卫，避免实体方法绕过状态机。
     */
    public void markPaid() {
        OrderDomainService.assertCanMarkPaid(this);
        this.status = OrderStatus.PAID;
    }

    /**
     * 订单 CREATED → CANCELLED，选修“取消订单”用；
     * 本轮不实现、不开放入口，方法签名保留。
     */
    public void cancel() {
        this.status = OrderStatus.CANCELLED;
    }
}
