package com.xingyun.training.pay.application.facade.query.impl;

import com.xingyun.training.pay.application.config.UserContextHolder;
import com.xingyun.training.pay.application.converter.PaymentConverter;
import com.xingyun.training.pay.application.facade.domain.OrderDomainFacade;
import com.xingyun.training.pay.application.facade.domain.PaymentDomainFacade;
import com.xingyun.training.pay.application.facade.query.PaymentQueryFacade;
import com.xingyun.training.pay.client.domain.response.payment.PaymentResponse;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.domain.aggregate.payment.root.Payment;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * <p> @description 通过关联订单核验支付单的账号归属。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
@Service
@RequiredArgsConstructor
public class PaymentQueryFacadeImpl implements PaymentQueryFacade {

    private final PaymentDomainFacade paymentDomainFacade;
    private final OrderDomainFacade orderDomainFacade;

    /** 查询当前账号的支付单，归属不匹配时视为不存在。 */
    @Override
    public PaymentResponse detail(String paymentNo) {
        Long accountId = UserContextHolder.requireBuyer().getAccountId();
        if (paymentNo == null || paymentNo.isBlank()) {
            throw new BizException(PayServiceErrorCode.PARAM_ERROR);
        }
        Payment payment = paymentDomainFacade.getByPaymentNo(paymentNo);
        try {
            orderDomainFacade.getByOrderNoAndAccountId(payment.getPaymentInfo().getOrderNo(), accountId);
        } catch (BizException exception) {
            if (exception.getErrorCode() == PayServiceErrorCode.ORDER_NOT_FOUND) {
                throw new BizException(PayServiceErrorCode.PAYMENT_NOT_FOUND);
            }
            throw exception;
        }
        return PaymentConverter.INSTANCE.toResponse(payment);
    }
}
