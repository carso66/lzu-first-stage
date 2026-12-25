package com.xingyun.training.pay.application.facade.domain.impl;

import com.xingyun.training.pay.application.facade.domain.PaymentDomainFacade;
import com.xingyun.training.pay.common.api.ErrorCode;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.domain.model.payment.Payment;
import com.xingyun.training.pay.domain.repository.PaymentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * 支付领域能力门面的实现：只组合支付单仓储，不编排身份、订单或 mock-success 状态机。
 * 行锁读取复用调用方的可写事务；条件更新同样由调用方事务决定提交或回滚。
 */
@Service
public class PaymentDomainFacadeImpl implements PaymentDomainFacade {

    private final PaymentRepository paymentRepository;

    /** 构造注入支付单仓储。 */
    public PaymentDomainFacadeImpl(PaymentRepository paymentRepository) {
        this.paymentRepository = paymentRepository;
    }

    /**
     * 插入支付单并回填持久化元数据。
     *
     * <p>本方法标独立本地事务（默认 REQUIRED 传播）：正常调用方
     * {@code PaymentCmdFacadeImpl.create} 不开启事务，因此由本方法的事务代理自行开启并在返回前提交，
     * 唯一约束冲突会在代理抛出异常前回滚，外层可安全重查。不要在本方法捕获并吞掉数据库异常。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Payment save(Payment payment) {
        return paymentRepository.save(payment);
    }

    /** 按支付单号宽容查询后转成本域 5101；其他仓储异常不在此改写。 */
    @Override
    public Payment getByPaymentNo(String paymentNo) {
        return paymentRepository.findByPaymentNo(paymentNo)
                .orElseThrow(() -> new BizException(ErrorCode.PAYMENT_NOT_FOUND));
    }

    /**
     * 加行锁读取支付单，必须由外层 mock-success 等可写事务调用；
     * 本方法不自行开启事务，否则无法把锁持有到两表状态更新结束。
     */
    @Override
    public Payment getByPaymentNoForUpdate(String paymentNo) {
        return paymentRepository.findByPaymentNoForUpdate(paymentNo)
                .orElseThrow(() -> new BizException(ErrorCode.PAYMENT_NOT_FOUND));
    }

    /** 直接委托按订单号宽容查询，返回 Optional 供编排层按数据关系损坏处理。 */
    @Override
    public Optional<Payment> findByOrderNo(String orderNo) {
        return paymentRepository.findByOrderNo(orderNo);
    }

    /** 委托 INIT→SUCCESS 条件更新，交由调用方按影响行数判断是否回滚。 */
    @Override
    public boolean markSuccessIfInit(String paymentNo) {
        return paymentRepository.markSuccessIfInit(paymentNo);
    }
}
