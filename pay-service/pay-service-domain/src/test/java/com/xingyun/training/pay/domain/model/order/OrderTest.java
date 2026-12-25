package com.xingyun.training.pay.domain.model.order;

import com.xingyun.training.pay.common.model.OrderStatus;
import com.xingyun.training.pay.common.api.ErrorCode;
import com.xingyun.training.pay.common.exception.BizException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * <p> @description 单元测试：OrderTest。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
class OrderTest {

    @Test
    void markPaid() {
        Order order = new Order();
        order.setStatus(OrderStatus.CREATED);
        order.markPaid();
        assertEquals(OrderStatus.PAID, order.getStatus());
    }

    @Test
    void cancel() {
        Order order = new Order();
        order.setStatus(OrderStatus.CREATED);
        order.cancel();
        assertEquals(OrderStatus.CANCELLED, order.getStatus());
    }

    /** ODS-12：实体方法同样必须经过领域守卫，终态订单不能被改成 PAID。 */
    @ParameterizedTest
    @EnumSource(value = OrderStatus.class, names = {"PAID", "CANCELLED"})
    void markPaidRejectsNonCreatedOrder(OrderStatus status) {
        Order order = new Order();
        order.setStatus(status);

        BizException exception = assertThrows(BizException.class, order::markPaid);

        assertEquals(ErrorCode.INVALID_STATUS.getCode(), exception.getCode());
        assertEquals(status, order.getStatus());
    }
}
