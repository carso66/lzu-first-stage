package com.xingyun.training.pay.application.facade.cmd.impl;

import com.xingyun.training.pay.application.converter.PaymentConverter;
import com.xingyun.training.pay.application.facade.cmd.PaymentCmdFacade;
import com.xingyun.training.pay.application.facade.domain.OrderDomainFacade;
import com.xingyun.training.pay.application.facade.domain.PaymentDomainFacade;
import com.xingyun.training.pay.client.request.CreatePaymentRequest;
import com.xingyun.training.pay.client.response.PaymentResponse;
import com.xingyun.training.pay.common.enums.order.OrderStatus;
import com.xingyun.training.pay.common.enums.payment.PaymentStatus;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.domain.aggregate.order.root.Order;
import com.xingyun.training.pay.domain.aggregate.payment.root.Payment;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * <p> @description 支付单命令门面实现：创建支付单与模拟支付成功。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Service
public class PaymentCmdFacadeImpl implements PaymentCmdFacade {

    private final OrderDomainFacade orderDomainFacade;
    private final PaymentDomainFacade paymentDomainFacade;

    public PaymentCmdFacadeImpl(OrderDomainFacade orderDomainFacade, PaymentDomainFacade paymentDomainFacade) {
        this.orderDomainFacade = orderDomainFacade;
        this.paymentDomainFacade = paymentDomainFacade;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PaymentResponse create(CreatePaymentRequest request) {
        Order order = orderDomainFacade.getOrder(request.getOrderNo());
        if (order.getStatus() != OrderStatus.CREATED) {
            throw new BizException(PayServiceErrorCode.INVALID_STATUS);
        }
        Payment payment = paymentDomainFacade.createPayment(request.getOrderNo(), order.getAmount());
        return PaymentConverter.INSTANCE.toResponse(payment);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PaymentResponse mockSuccess(String paymentNo) {
        Payment payment = paymentDomainFacade.getPayment(paymentNo);
        if (payment.getStatus() == PaymentStatus.SUCCESS) {
            return PaymentConverter.INSTANCE.toResponse(payment);
        }
        paymentDomainFacade.markSuccess(paymentNo);
        orderDomainFacade.markPaid(payment.getOrderNo());
        return PaymentConverter.INSTANCE.toResponse(paymentDomainFacade.getPayment(paymentNo));
    }
}
