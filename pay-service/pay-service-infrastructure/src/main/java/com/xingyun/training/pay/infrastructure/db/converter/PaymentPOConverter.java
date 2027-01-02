package com.xingyun.training.pay.infrastructure.db.converter;

import com.xingyun.training.pay.common.enums.payment.PaymentStatus;
import com.xingyun.training.pay.domain.aggregate.payment.root.Payment;
import com.xingyun.training.pay.infrastructure.db.entity.PaymentPO;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

/**
 * <p> @description 支付单聚合根与支付单表 PO 的 MapStruct 转换器。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface PaymentPOConverter {

    PaymentPOConverter INSTANCE = Mappers.getMapper(PaymentPOConverter.class);

    PaymentPO toPO(Payment payment);

    Payment toDomain(PaymentPO po);

    default String fromStatus(PaymentStatus status) {
        return status == null ? null : status.name();
    }

    default PaymentStatus toStatus(String status) {
        return status == null ? null : PaymentStatus.from(status);
    }
}
