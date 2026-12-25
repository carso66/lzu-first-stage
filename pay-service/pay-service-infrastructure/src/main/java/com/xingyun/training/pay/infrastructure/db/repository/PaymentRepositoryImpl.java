package com.xingyun.training.pay.infrastructure.db.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.xingyun.training.pay.common.enums.payment.PaymentStatusEnum;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.domain.aggregate.payment.repository.PaymentRepository;
import com.xingyun.training.pay.domain.aggregate.payment.root.Payment;
import com.xingyun.training.pay.infrastructure.db.converter.PaymentPOConverter;
import com.xingyun.training.pay.infrastructure.db.entity.PaymentPO;
import com.xingyun.training.pay.infrastructure.db.mapper.PaymentMapper;
import java.util.Optional;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 支付单仓储，唯一索引冲突原样抛给应用层，不在失败事务中吞异常重试。
 * @author 郭子杰
 * @date 2026-12-25
 */
@Repository
public class PaymentRepositoryImpl implements PaymentRepository {

    private final PaymentMapper payments;

    /** 构造器注入支付单表Mapper。 */
    public PaymentRepositoryImpl(PaymentMapper payments) {
        this.payments = payments;
    }

    /** {@inheritDoc} */
    @Override
    public Optional<Payment> findByPaymentNo(String paymentNo) {
        RepositorySupport.requireBusinessNo(paymentNo);
        return find(Wrappers.<PaymentPO>lambdaQuery().eq(PaymentPO::getPaymentNo, paymentNo));
    }

    /** {@inheritDoc} */
    @Override
    public Optional<Payment> findByOrderNo(String orderNo) {
        RepositorySupport.requireBusinessNo(orderNo);
        return find(Wrappers.<PaymentPO>lambdaQuery().eq(PaymentPO::getOrderNo, orderNo));
    }

    /** {@inheritDoc} */
    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<Payment> findByOrderNoForUpdate(String orderNo) {
        RepositorySupport.requireBusinessNo(orderNo);
        return find(Wrappers.<PaymentPO>lambdaQuery()
                .eq(PaymentPO::getOrderNo, orderNo).last(RepositorySupport.FOR_UPDATE));
    }

    /** {@inheritDoc} */
    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<Payment> findByPaymentNoForUpdate(String paymentNo) {
        RepositorySupport.requireBusinessNo(paymentNo);
        return find(Wrappers.<PaymentPO>lambdaQuery()
                .eq(PaymentPO::getPaymentNo, paymentNo).last(RepositorySupport.FOR_UPDATE));
    }

    /** {@inheritDoc} */
    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Payment save(Payment payment) {
        RepositorySupport.requireNew(payment);
        RepositorySupport.requireBusinessNo(payment.getPaymentNo());
        RepositorySupport.requireBusinessNo(payment.getOrderNo());
        if (payment.getStatus() == null || payment.getAmount() == null) {
            throw new BizException(PayServiceErrorCode.PARAM_ERROR);
        }
        RepositorySupport.initialize(payment, System.currentTimeMillis());
        PaymentPO po = PaymentPOConverter.INSTANCE.toPO(payment);
        payments.insert(po);
        payment.setId(po.getId());
        return payment;
    }

    /** {@inheritDoc} */
    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public boolean updateStatus(String paymentNo, PaymentStatusEnum expectedStatus, PaymentStatusEnum targetStatus) {
        RepositorySupport.requireBusinessNo(paymentNo);
        if (expectedStatus == null || targetStatus == null) {
            throw new BizException(PayServiceErrorCode.PARAM_ERROR);
        }
        return payments.update(null, Wrappers.<PaymentPO>lambdaUpdate()
                .eq(PaymentPO::getPaymentNo, paymentNo).eq(PaymentPO::getStatus, expectedStatus.name())
                .set(PaymentPO::getStatus, targetStatus.name())
                .set(PaymentPO::getUpdatedAt, System.currentTimeMillis())) == 1;
    }

    private Optional<Payment> find(LambdaQueryWrapper<PaymentPO> query) {
        return Optional.ofNullable(payments.selectOne(query)).map(PaymentPOConverter.INSTANCE::toDomain);
    }
}
