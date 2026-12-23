package com.xingyun.training.pay.domain.service;

import com.xingyun.training.pay.common.enums.order.OrderStatusEnum;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.domain.aggregate.order.root.Order;

/**
 * <p> @description 订单静态领域服务，承接骨架已有的支付和取消状态修改。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
public final class OrderDomainService {

    private OrderDomainService() {
    }

    /** 将待支付订单标记为已支付。 */
    public static void markPaid(Order order) {
        requireCreated(order);
        order.getOrderInfo().setStatus(OrderStatusEnum.PAID);
    }

    /** 将待支付订单标记为已取消。 */
    public static void cancel(Order order) {
        requireCreated(order);
        order.getOrderInfo().setStatus(OrderStatusEnum.CANCELLED);
    }

    private static void requireCreated(Order order) {
        if (order == null || order.getOrderInfo() == null
                || order.getOrderInfo().getStatus() != OrderStatusEnum.CREATED) {
            throw new BizException(PayServiceErrorCode.INVALID_STATUS);
        }
    }
}
