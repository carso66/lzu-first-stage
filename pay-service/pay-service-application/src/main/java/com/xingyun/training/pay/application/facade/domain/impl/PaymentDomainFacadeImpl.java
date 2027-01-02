package com.xingyun.training.pay.application.facade.domain.impl;

import com.xingyun.training.pay.application.facade.domain.PaymentDomainFacade;
import com.xingyun.training.pay.common.enums.payment.PaymentStatus;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.common.util.BizNoGenerator;
import com.xingyun.training.pay.domain.aggregate.payment.repository.PaymentRepository;
import com.xingyun.training.pay.domain.aggregate.payment.root.Payment;
import com.xingyun.training.pay.domain.service.PaymentDomainService;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * <p> @description 支付单域门面实现：单聚合原子能力组合。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Service
public class PaymentDomainFacadeImpl implements PaymentDomainFacade {

    private final PaymentRepository paymentRepository;

    public PaymentDomainFacadeImpl(PaymentRepository paymentRepository) {
        this.paymentRepository = paymentRepository;
    }

    @Override
    public Payment createPayment(String orderNo, Long amount) {
        Optional<Payment> existing = paymentRepository.findByOrderNo(orderNo);
        if (existing.isPresent()) {
            Payment payment = existing.get();
            if (payment.getStatus() == PaymentStatus.INIT) {
                return payment;
            }
            if (payment.getStatus() == PaymentStatus.SUCCESS) {
                throw new BizException(PayServiceErrorCode.DUPLICATE_PAY);
            }
        }
        Payment payment = new Payment();
        payment.setPaymentNo(BizNoGenerator.paymentNo());
        payment.setOrderNo(orderNo);
        payment.setAmount(amount);
        payment.setStatus(PaymentStatus.INIT);
        payment.setIdempotentKey(PaymentDomainService.buildIdempotentKey(orderNo));
        return paymentRepository.save(payment);
    }

    @Override
    public Payment getPayment(String paymentNo) {
        return paymentRepository.findByPaymentNo(paymentNo)
                .orElseThrow(() -> new BizException(PayServiceErrorCode.PAYMENT_NOT_FOUND));
    }

    @Override
    public boolean markSuccess(String paymentNo) {
        Payment payment = getPayment(paymentNo);
        PaymentDomainService.assertCanMockSuccess(payment);
        if (payment.getStatus() == PaymentStatus.SUCCESS) {
            return true;
        }
        boolean updated = paymentRepository.updateStatus(paymentNo, PaymentStatus.INIT, PaymentStatus.SUCCESS);
        if (!updated) {
            throw new BizException(PayServiceErrorCode.INVALID_STATUS);
        }
        return true;
    }
}
