package com.xingyun.training.pay.infrastructure.db.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.xingyun.training.pay.common.enums.payment.PaymentStatus;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.domain.aggregate.payment.repository.PaymentRepository;
import com.xingyun.training.pay.domain.aggregate.payment.root.Payment;
import com.xingyun.training.pay.infrastructure.db.converter.PaymentPOConverter;
import com.xingyun.training.pay.infrastructure.db.entity.PaymentPO;
import com.xingyun.training.pay.infrastructure.db.mapper.PaymentMapper;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * <p> @description 支付单仓储实现：基于 MyBatis-Plus。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Repository
public class PaymentRepositoryImpl implements PaymentRepository {

    private final PaymentMapper paymentMapper;

    public PaymentRepositoryImpl(PaymentMapper paymentMapper) {
        this.paymentMapper = paymentMapper;
    }

    @Override
    public Optional<Payment> findByPaymentNo(String paymentNo) {
        PaymentPO po = paymentMapper.selectOne(new LambdaQueryWrapper<PaymentPO>()
                .eq(PaymentPO::getPaymentNo, paymentNo));
        return po == null ? Optional.empty() : Optional.of(PaymentPOConverter.INSTANCE.toDomain(po));
    }

    @Override
    public Optional<Payment> findByOrderNo(String orderNo) {
        PaymentPO po = paymentMapper.selectOne(new LambdaQueryWrapper<PaymentPO>()
                .eq(PaymentPO::getOrderNo, orderNo));
        return po == null ? Optional.empty() : Optional.of(PaymentPOConverter.INSTANCE.toDomain(po));
    }

    @Override
    public Payment save(Payment payment) {
        PaymentPO po = PaymentPOConverter.INSTANCE.toPO(payment);
        if (po == null || po.getId() != null) {
            throw new BizException(PayServiceErrorCode.PARAM_ERROR);
        }
        long now = System.currentTimeMillis();
        po.setCreatedAt(now);
        po.setUpdatedAt(now);
        po.setVersion(0);
        paymentMapper.insert(po);
        payment.setId(po.getId());
        payment.setCreatedAt(po.getCreatedAt());
        payment.setUpdatedAt(po.getUpdatedAt());
        payment.setVersion(po.getVersion());
        return payment;
    }

    @Override
    public boolean updateStatus(String paymentNo, PaymentStatus from, PaymentStatus to) {
        int rows = paymentMapper.update(null, new LambdaUpdateWrapper<PaymentPO>()
                .set(PaymentPO::getStatus, to.name())
                .set(PaymentPO::getUpdatedAt, System.currentTimeMillis())
                .eq(PaymentPO::getPaymentNo, paymentNo)
                .eq(PaymentPO::getStatus, from.name()));
        return rows > 0;
    }
}
