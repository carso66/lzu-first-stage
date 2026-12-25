package com.xingyun.training.pay.application.converter;

import com.xingyun.training.pay.application.domain.response.payment.PaymentResponseVO;
import com.xingyun.training.pay.client.response.PaymentResponse;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;
import org.mapstruct.factory.Mappers;

/**
 * 支付 client 响应转 HTTP VO，只复制字段，不重新判断状态。
 */
@Mapper(builder = @Builder(disableBuilder = true), unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface PaymentVOConverter {

    /** 编译期生成的静态转换器实例。 */
    PaymentVOConverter INSTANCE = Mappers.getMapper(PaymentVOConverter.class);

    /** 复制 paymentNo、orderNo、amount 与 status。 */
    PaymentResponseVO toVO(PaymentResponse response);
}
