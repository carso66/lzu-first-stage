package com.xingyun.training.pay.application.converter;

import com.xingyun.training.pay.client.response.PaymentResponse;
import com.xingyun.training.pay.common.enums.payment.PaymentStatus;
import com.xingyun.training.pay.domain.aggregate.payment.root.Payment;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

/**
 * <p> @description 支付单对象转换器：Domain -> Response。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface PaymentConverter {

    PaymentConverter INSTANCE = Mappers.getMapper(PaymentConverter.class);

    PaymentResponse toResponse(Payment payment);

    default String map(PaymentStatus status) {
        return status == null ? null : status.name();
    }
}
