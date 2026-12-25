package com.xingyun.training.pay.application.facade.domain.impl;

import com.xingyun.training.pay.application.facade.domain.PaymentDomainFacade;
import com.xingyun.training.pay.common.api.ErrorCode;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.domain.model.payment.Payment;
import com.xingyun.training.pay.domain.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * 支付聚合的读取、保存和条件更新门面。
 * <p>W3 本轮第 9 步新增。
 *
 * @author 唐荣君
 * @date 2026-12-25
 */
@Service
@RequiredArgsConstructor
public class PaymentDomainFacadeImpl implements PaymentDomainFacade {

    /** 交易库的支付仓储。 */
    private final PaymentRepository payments;

    /**
     * {@inheritDoc}
     * <p>用于查询或回调等必须有支付单的场景。查到支付单后，调用方还需要用其关联订单号
     * 和可信买家 ID 核对归属，再对外返回数据或尝试写入。
     */
    @Override
    public Payment getByPaymentNo(String paymentNo) {
        return payments.findByPaymentNo(paymentNo)
                .orElseThrow(() -> new BizException(ErrorCode.PAYMENT_NOT_FOUND));
    }

    /**
     * {@inheritDoc}
     * <p>用于发起支付前查重。没有记录是首发支付的正常情况，因此保留空结果供调用方决定是否创建。
     */
    @Override
    public Optional<Payment> findByOrderNo(String orderNo) {
        return payments.findByOrderNo(orderNo);
    }

    /** {@inheritDoc} */
    @Override
    public Payment save(Payment payment) {
        return payments.save(payment);
    }

    /**
     * {@inheritDoc}
     * <p>重点方法：这里把数据库的更新行数原样交给调用方。返回 1 表示本次把支付单从
     * {@code INIT} 改成了 {@code SUCCESS}。返回 0 表示没有命中旧状态，
     * 重复回调或并发更新都可能走到此分支，调用方需要结合最新状态决定结果。
     */
    @Override
    public int markSuccessIfInit(String paymentNo) {
        return payments.markSuccessIfInit(paymentNo);
    }
}
