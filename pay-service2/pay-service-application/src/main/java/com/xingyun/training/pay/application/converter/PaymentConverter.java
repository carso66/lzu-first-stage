package com.xingyun.training.pay.application.converter;

import com.xingyun.training.pay.client.domain.response.payment.PaymentResponse;
import com.xingyun.training.pay.common.enums.payment.PaymentStatusEnum;
import com.xingyun.training.pay.domain.aggregate.payment.root.Payment;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

/**
 * <p> @description 将支付聚合转换为应用响应。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface PaymentConverter {

    /** 静态转换器实例。 */
    PaymentConverter INSTANCE = Mappers.getMapper(PaymentConverter.class);

    /** 展开支付单信息，返回业务单号、订单金额和状态。 */
    @Mapping(target = ".", source = "paymentInfo")
    PaymentResponse toResponse(Payment payment);

    /** 读取对外支付状态编码。 */
    default String toStatusCode(PaymentStatusEnum status) {
        return status == null ? null : status.getCode();
    }
}
