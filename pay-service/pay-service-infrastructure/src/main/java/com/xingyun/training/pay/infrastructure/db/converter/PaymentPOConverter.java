package com.xingyun.training.pay.infrastructure.db.converter;

import com.xingyun.training.pay.common.enums.payment.PaymentStatusEnum;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.domain.aggregate.payment.root.Payment;
import com.xingyun.training.pay.infrastructure.db.entity.PaymentPO;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;
import org.mapstruct.factory.Mappers;

/**
 * 支付聚合与单表PO转换，严格处理数据库状态。
 * @author 郭子杰
 * @date 2026-12-25
 */
@Mapper(builder = @Builder(disableBuilder = true), unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface PaymentPOConverter {

    /** 静态转换实例。 */
    PaymentPOConverter INSTANCE = Mappers.getMapper(PaymentPOConverter.class);

    /** 全字段转换为PO。 */
    PaymentPO toPO(Payment payment);

    /** 全字段转换为领域支付单。 */
    Payment toDomain(PaymentPO po);

    /** 可空状态写入名称。 */
    default String fromStatus(PaymentStatusEnum status) {
        return status == null ? null : status.name();
    }

    /** 数据库未知状态抛内部错误，不静默设置INIT。 */
    default PaymentStatusEnum toStatus(String value) {
        if (value == null) {
            return null;
        }
        try {
            return PaymentStatusEnum.valueOf(value);
        } catch (IllegalArgumentException exception) {
            BizException error = new BizException(PayServiceErrorCode.INTERNAL_ERROR);
            error.initCause(exception);
            throw error;
        }
    }
}
