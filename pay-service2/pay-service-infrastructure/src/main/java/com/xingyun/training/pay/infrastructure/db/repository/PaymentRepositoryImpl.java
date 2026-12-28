package com.xingyun.training.pay.infrastructure.db.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.xingyun.training.pay.common.enums.payment.PaymentStatusEnum;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.domain.aggregate.BaseEntity;
import com.xingyun.training.pay.domain.aggregate.payment.repository.PaymentRepository;
import com.xingyun.training.pay.domain.aggregate.payment.root.Payment;
import com.xingyun.training.pay.infrastructure.db.converter.PaymentPOConverter;
import com.xingyun.training.pay.infrastructure.db.entity.PaymentPO;
import com.xingyun.training.pay.infrastructure.db.mapper.PaymentMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * <p> @description 持久化支付单，提供幂等查重、加锁重读和条件状态更新。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
@Repository
@RequiredArgsConstructor
public class PaymentRepositoryImpl implements PaymentRepository {

    private static final String FOR_UPDATE = "FOR UPDATE";

    private final PaymentMapper paymentMapper;

    /** 按支付单号查询支付单。 */
    @Override
    public Optional<Payment> findByPaymentNo(String paymentNo) {
        return findPayment(new LambdaQueryWrapper<PaymentPO>().eq(PaymentPO::getPaymentNo, paymentNo));
    }

    /** 按订单号查询关联支付单。 */
    @Override
    public Optional<Payment> findByOrderNo(String orderNo) {
        return findPayment(byOrderNo(orderNo));
    }

    /** 取得订单锁后，在同一事务内按订单号加锁重读支付单。 */
    @Override
    public Optional<Payment> findByOrderNoForUpdate(String orderNo) {
        return findPayment(byOrderNo(orderNo).last(FOR_UPDATE));
    }

    /** 取得订单锁后，在同一事务内按支付单号和订单号加锁重读。 */
    @Override
    public Optional<Payment> findByPaymentNoAndOrderNoForUpdate(String paymentNo, String orderNo) {
        return findPayment(byOrderNo(orderNo).eq(PaymentPO::getPaymentNo, paymentNo).last(FOR_UPDATE));
    }

    /** 仅新增支付单，写入成功后回填主键及审计字段。 */
    @Override
    public Payment save(Payment payment) {
        if (payment == null || payment.getId() != null || payment.getPaymentInfo() == null) {
            throw new BizException(PayServiceErrorCode.PARAM_ERROR);
        }
        long now = System.currentTimeMillis();
        PaymentPO po = PaymentPOConverter.INSTANCE.toPO(payment);
        po.setCreatedAt(now);
        po.setUpdatedAt(now);
        po.setVersion(BaseEntity.INITIAL_VERSION);
        if (po.getStatus() == null) {
            po.setStatus(PaymentStatusEnum.INIT.getCode());
        }
        paymentMapper.insert(po);

        payment.setId(po.getId());
        payment.setCreatedAt(po.getCreatedAt());
        payment.setUpdatedAt(po.getUpdatedAt());
        payment.setVersion(po.getVersion());
        payment.getPaymentInfo().setStatus(PaymentStatusEnum.from(po.getStatus()));
        return payment;
    }

    /** 将指定订单的 INIT 支付单条件更新为 SUCCESS。 */
    @Override
    public int markSuccess(String paymentNo, String orderNo, Long updatedAt) {
        return updateInitStatus(paymentNo, orderNo, updatedAt, PaymentStatusEnum.SUCCESS);
    }

    /** 将指定订单的 INIT 支付单条件更新为 FAILED。 */
    @Override
    public int markFailed(String paymentNo, String orderNo, Long updatedAt) {
        return updateInitStatus(paymentNo, orderNo, updatedAt, PaymentStatusEnum.FAILED);
    }

    private Optional<Payment> findPayment(LambdaQueryWrapper<PaymentPO> query) {
        return Optional.ofNullable(paymentMapper.selectOne(query)).map(PaymentPOConverter.INSTANCE::toDomain);
    }

    private LambdaQueryWrapper<PaymentPO> byOrderNo(String orderNo) {
        return new LambdaQueryWrapper<PaymentPO>().eq(PaymentPO::getOrderNo, orderNo);
    }

    private int updateInitStatus(String paymentNo, String orderNo, Long updatedAt, PaymentStatusEnum target) {
        return paymentMapper.update(null, new LambdaUpdateWrapper<PaymentPO>()
                .eq(PaymentPO::getPaymentNo, paymentNo)
                .eq(PaymentPO::getOrderNo, orderNo)
                .eq(PaymentPO::getStatus, PaymentStatusEnum.INIT.getCode())
                .set(PaymentPO::getStatus, target.getCode())
                .set(PaymentPO::getUpdatedAt, updatedAt));
    }
}
