package com.xingyun.training.pay.infrastructure.repository.payment;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.xingyun.training.pay.common.api.ErrorCode;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.model.PaymentStatus;
import com.xingyun.training.pay.domain.model.payment.Payment;
import com.xingyun.training.pay.domain.repository.PaymentRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Optional;

/**
 * 支付单的 MyBatis-Plus 仓储实现。
 *
 * <p>行锁复用调用方的真实可写事务，不在仓储内开启短事务；
 * 条件更新用 WHERE 旧状态与 version 自增共同保证并发下最多一次状态流转。
 */
@Repository
public class PaymentRepositoryImpl implements PaymentRepository {
    /** 与 payment.payment_no / payment.order_no 的列长度保持一致。 */
    private static final int BUSINESS_NO_MAX_LENGTH = 64;
    /** 与 payment.idempotent_key 的列长度保持一致。 */
    private static final int IDEMPOTENT_KEY_MAX_LENGTH = 128;

    private final PaymentMapper paymentMapper;

    /** 构造注入单表 Mapper，转换器继续使用编译生成的静态实例。 */
    public PaymentRepositoryImpl(PaymentMapper paymentMapper) {
        this.paymentMapper = paymentMapper;
    }

    /** 按支付单号做普通查询，不加锁、不写库。 */
    @Override
    public Optional<Payment> findByPaymentNo(String paymentNo) {
        requireBusinessNo(paymentNo);
        return Optional.ofNullable(paymentMapper.selectOne(new LambdaQueryWrapper<PaymentPO>()
                        .eq(PaymentPO::getPaymentNo, paymentNo)))
                .map(PaymentPOConverter.INSTANCE::toDomain);
    }

    /** 按订单一支付单的唯一关系读取；不存在返回 empty。 */
    @Override
    public Optional<Payment> findByOrderNo(String orderNo) {
        requireBusinessNo(orderNo);
        return Optional.ofNullable(paymentMapper.selectOne(new LambdaQueryWrapper<PaymentPO>()
                        .eq(PaymentPO::getOrderNo, orderNo)))
                .map(PaymentPOConverter.INSTANCE::toDomain);
    }

    /**
     * 复用调用方可写事务执行 FOR UPDATE 当前读，锁保持到外层提交或回滚。
     * 无事务或只读事务不能保证锁持续到业务结束，在访问 Mapper 前直接拒绝。
     * FOR UPDATE 是固定 SQL 后缀，paymentNo 仍由 Wrapper 参数绑定，不拼接用户输入。
     */
    @Override
    public Optional<Payment> findByPaymentNoForUpdate(String paymentNo) {
        requireBusinessNo(paymentNo);
        if (!TransactionSynchronizationManager.isActualTransactionActive()
                || TransactionSynchronizationManager.isCurrentTransactionReadOnly()) {
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }
        LambdaQueryWrapper<PaymentPO> query = new LambdaQueryWrapper<PaymentPO>()
                .eq(PaymentPO::getPaymentNo, paymentNo)
                .last("FOR UPDATE");
        return Optional.ofNullable(paymentMapper.selectOne(query))
                .map(PaymentPOConverter.INSTANCE::toDomain);
    }

    /** 新增支付单并回填全部持久化元数据；唯一冲突不在此吞掉，由调用方按方案重查/处理。 */
    @Override
    public Payment save(Payment payment) {
        validateForSave(payment);
        PaymentPO po = PaymentPOConverter.INSTANCE.toPO(payment);
        long now = System.currentTimeMillis();
        po.setCreatedAt(now);
        po.setUpdatedAt(now);
        po.setVersion(0);
        if (paymentMapper.insert(po) != 1 || po.getId() == null || po.getId() <= 0) {
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }
        payment.setId(po.getId());
        payment.setCreatedAt(po.getCreatedAt());
        payment.setUpdatedAt(po.getUpdatedAt());
        payment.setVersion(po.getVersion());
        return payment;
    }

    /** 只更新 INIT 状态的支付单为 SUCCESS，同时更新时间并递增版本，返回影响行数是否为 1。 */
    @Override
    public boolean markSuccessIfInit(String paymentNo) {
        requireBusinessNo(paymentNo);
        LambdaUpdateWrapper<PaymentPO> update = new LambdaUpdateWrapper<PaymentPO>()
                .eq(PaymentPO::getPaymentNo, paymentNo)
                .eq(PaymentPO::getStatus, PaymentStatus.INIT.name())
                .set(PaymentPO::getStatus, PaymentStatus.SUCCESS.name())
                .set(PaymentPO::getUpdatedAt, System.currentTimeMillis())
                .setSql("version = version + 1");
        return paymentMapper.update(null, update) == 1;
    }

    /** 业务编号不得为空或超长；不在仓储内做去空格，保持外部传入值的精确语义。 */
    private void requireBusinessNo(String value) {
        if (value == null || value.isBlank() || value.length() > BUSINESS_NO_MAX_LENGTH) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
    }

    /** 保存前校验新增对象、字段范围及 DDL 长度；不跨表查询订单，也不替代领域状态规则。 */
    private void validateForSave(Payment payment) {
        if (payment == null || payment.getId() != null
                || payment.getPaymentNo() == null || payment.getPaymentNo().isBlank()
                || payment.getPaymentNo().length() > BUSINESS_NO_MAX_LENGTH
                || payment.getOrderNo() == null || payment.getOrderNo().isBlank()
                || payment.getOrderNo().length() > BUSINESS_NO_MAX_LENGTH
                || payment.getStatus() == null || payment.getAmount() == null || payment.getAmount() < 0
                || (payment.getIdempotentKey() != null
                    && payment.getIdempotentKey().length() > IDEMPOTENT_KEY_MAX_LENGTH)) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
    }
}
