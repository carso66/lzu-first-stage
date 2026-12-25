package com.xingyun.training.pay.infrastructure.db.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.xingyun.training.pay.common.api.ErrorCode;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.model.PaymentStatus;
import com.xingyun.training.pay.domain.model.BaseEntity;
import com.xingyun.training.pay.domain.model.payment.Payment;
import com.xingyun.training.pay.domain.repository.PaymentRepository;
import com.xingyun.training.pay.infrastructure.db.converter.PaymentPOConverter;
import com.xingyun.training.pay.infrastructure.db.entity.PaymentPO;
import com.xingyun.training.pay.infrastructure.db.mapper.PaymentMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * 使用支付单表 Mapper 持久化支付聚合。
 * <p>W3 本轮第 7 步新增。
 *
 * @author 唐荣君
 * @date 2026-12-25
 */
@Repository
@RequiredArgsConstructor
public class PaymentRepositoryImpl implements PaymentRepository {

    /** 支付单表 Mapper。 */
    private final PaymentMapper paymentMapper;

    /** {@inheritDoc} */
    @Override
    public Optional<Payment> findByPaymentNo(String paymentNo) {
        PaymentPO row = paymentMapper.selectOne(new LambdaQueryWrapper<PaymentPO>()
                .eq(PaymentPO::getPaymentNo, paymentNo));
        return Optional.ofNullable(row).map(PaymentPOConverter.INSTANCE::toDomain);
    }

    /** {@inheritDoc} */
    @Override
    public Optional<Payment> findByOrderNo(String orderNo) {
        PaymentPO row = paymentMapper.selectOne(new LambdaQueryWrapper<PaymentPO>()
                .eq(PaymentPO::getOrderNo, orderNo));
        return Optional.ofNullable(row).map(PaymentPOConverter.INSTANCE::toDomain);
    }

    /** {@inheritDoc} */
    @Override
    public Payment save(Payment payment) {
        if (payment == null || payment.getId() != null) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        long now = System.currentTimeMillis();
        PaymentPO row = PaymentPOConverter.INSTANCE.toPO(payment);
        row.setCreatedAt(now);
        row.setUpdatedAt(now);
        row.setVersion(BaseEntity.INITIAL_VERSION);
        if (paymentMapper.insert(row) != 1 || row.getId() == null) {
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }

        payment.setId(row.getId());
        payment.setCreatedAt(now);
        payment.setUpdatedAt(now);
        payment.setVersion(row.getVersion());
        return payment;
    }

    /** {@inheritDoc} */
    @Override
    public int markSuccessIfInit(String paymentNo) {
        return paymentMapper.update(null, new LambdaUpdateWrapper<PaymentPO>()
                .eq(PaymentPO::getPaymentNo, paymentNo)
                .eq(PaymentPO::getStatus, PaymentStatus.INIT.name())
                .set(PaymentPO::getStatus, PaymentStatus.SUCCESS.name())
                .set(PaymentPO::getUpdatedAt, System.currentTimeMillis()));
    }
}
