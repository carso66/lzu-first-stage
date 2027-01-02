package com.xingyun.training.pay.domain.service;

import com.xingyun.training.pay.common.enums.order.OrderStatus;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.domain.aggregate.order.entity.OrderItem;
import com.xingyun.training.pay.domain.aggregate.order.root.Order;

import java.util.List;

/**
 * <p> @description 订单领域服务：计价与状态校验等静态纯函数。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
public final class OrderDomainService {

    private OrderDomainService() {
    }

    public static long calcItemAmount(long price, int quantity) {
        return price * quantity;
    }

    public static long calcOrderAmount(List<OrderItem> items) {
        long total = 0L;
        for (OrderItem item : items) {
            total += item.getAmount();
        }
        return total;
    }

    public static void assertCanPay(Order order) {
        if (order.getStatus() != OrderStatus.CREATED) {
            throw new BizException(PayServiceErrorCode.INVALID_STATUS);
        }
    }

    public static void assertCanCancel(Order order) {
        if (order.getStatus() != OrderStatus.CREATED) {
            throw new BizException(PayServiceErrorCode.INVALID_STATUS);
        }
    }
}
