package com.xingyun.training.pay.domain.service;

import com.xingyun.training.pay.common.enums.payment.PaymentStatusEnum;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.domain.aggregate.order.entity.OrderInfo;
import com.xingyun.training.pay.domain.aggregate.order.root.Order;
import com.xingyun.training.pay.domain.aggregate.payment.entity.PaymentInfo;
import com.xingyun.training.pay.domain.aggregate.payment.root.Payment;

/**
 * <p> @description 支付静态领域服务，定义支付单初始化、复用校验与状态流转规则。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
public final class PaymentDomainService {

    private PaymentDomainService() {
    }

    /** 取订单号及订单总金额创建 INIT 支付单。 */
    public static Payment create(String paymentNo, Order order) {
        OrderDomainService.assertPayable(order);
        OrderInfo orderInfo = order.getOrderInfo();
        if (paymentNo == null || paymentNo.isBlank()
                || orderInfo.getOrderNo() == null || orderInfo.getOrderNo().isBlank()
                || orderInfo.getAmount() == null || orderInfo.getAmount() <= 0) {
            throw new BizException(PayServiceErrorCode.PARAM_ERROR);
        }
        Payment payment = new Payment();
        PaymentInfo info = payment.getPaymentInfo();
        info.setPaymentNo(paymentNo);
        info.setOrderNo(orderInfo.getOrderNo());
        info.setAmount(orderInfo.getAmount());
        info.setStatus(PaymentStatusEnum.INIT);
        return payment;
    }

    /** 校验已有支付单可复用，仅 INIT 状态允许复用。 */
    public static void assertReusable(Payment payment) {
        if (payment == null || payment.getPaymentInfo() == null
                || payment.getPaymentInfo().getStatus() != PaymentStatusEnum.INIT) {
            throw new BizException(PayServiceErrorCode.INVALID_STATUS);
        }
    }

    /** 将 INIT 支付单标记为 SUCCESS，重复回调由调用方复用已成功结果。 */
    public static void markSuccess(Payment payment) {
        assertReusable(payment);
        payment.getPaymentInfo().setStatus(PaymentStatusEnum.SUCCESS);
    }

    /** 将 INIT 支付单标记为 FAILED。 */
    public static void markFailed(Payment payment) {
        assertReusable(payment);
        payment.getPaymentInfo().setStatus(PaymentStatusEnum.FAILED);
    }
}
