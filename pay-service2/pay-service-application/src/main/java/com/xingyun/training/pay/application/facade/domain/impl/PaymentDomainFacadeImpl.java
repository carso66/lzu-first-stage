package com.xingyun.training.pay.application.facade.domain.impl;

import com.xingyun.training.pay.application.facade.domain.PaymentDomainFacade;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.domain.aggregate.payment.entity.PaymentInfo;
import com.xingyun.training.pay.domain.aggregate.payment.repository.PaymentRepository;
import com.xingyun.training.pay.domain.aggregate.payment.root.Payment;
import com.xingyun.training.pay.domain.service.PaymentDomainService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * <p> @description 支付领域门面，提供支付单读取、新增和条件状态流转。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
@Service
@RequiredArgsConstructor
public class PaymentDomainFacadeImpl implements PaymentDomainFacade {

    private final PaymentRepository paymentRepository;

    /** 按支付单号查询，缺失时抛支付单不存在。 */
    @Override
    public Payment getByPaymentNo(String paymentNo) {
        return paymentRepository.findByPaymentNo(paymentNo)
                .orElseThrow(() -> new BizException(PayServiceErrorCode.PAYMENT_NOT_FOUND));
    }

    /** 在取得订单锁后，按订单号加锁读取已存在的支付单。 */
    @Override
    public Optional<Payment> findByOrderNoForUpdate(String orderNo) {
        return paymentRepository.findByOrderNoForUpdate(orderNo);
    }

    /** 按支付单号及订单号加锁读取，缺失时抛支付单不存在。 */
    @Override
    public Payment lockByPaymentNoAndOrderNo(String paymentNo, String orderNo) {
        return paymentRepository.findByPaymentNoAndOrderNoForUpdate(paymentNo, orderNo)
                .orElseThrow(() -> new BizException(PayServiceErrorCode.PAYMENT_NOT_FOUND));
    }

    /** 持久化初始化支付单并返回回填主键的聚合。 */
    @Override
    public Payment save(Payment payment) {
        PaymentDomainService.assertReusable(payment);
        return paymentRepository.save(payment);
    }

    /** 将已锁定的初始化支付单标记为成功。 */
    @Override
    public void markSuccess(Payment payment) {
        PaymentDomainService.assertReusable(payment);
        PaymentInfo info = payment.getPaymentInfo();
        long updatedAt = System.currentTimeMillis();
        requireUpdated(paymentRepository.markSuccess(info.getPaymentNo(), info.getOrderNo(), updatedAt));
        PaymentDomainService.markSuccess(payment);
        payment.setUpdatedAt(updatedAt);
    }

    /** 将已锁定的初始化支付单标记为失败。 */
    @Override
    public void markFailed(Payment payment) {
        PaymentDomainService.assertReusable(payment);
        PaymentInfo info = payment.getPaymentInfo();
        long updatedAt = System.currentTimeMillis();
        requireUpdated(paymentRepository.markFailed(info.getPaymentNo(), info.getOrderNo(), updatedAt));
        PaymentDomainService.markFailed(payment);
        payment.setUpdatedAt(updatedAt);
    }

    private void requireUpdated(int affectedRows) {
        if (affectedRows != 1) {
            throw new BizException(PayServiceErrorCode.INVALID_STATUS);
        }
    }
}
