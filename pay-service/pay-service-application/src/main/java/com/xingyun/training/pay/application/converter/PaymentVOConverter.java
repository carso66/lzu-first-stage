package com.xingyun.training.pay.application.converter;

import com.xingyun.training.pay.application.domain.response.payment.PaymentResponseVO;
import com.xingyun.training.pay.client.response.PaymentResponse;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

/**
 * <p> @description 支付响应转换器：Response → VO。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface PaymentVOConverter {
    PaymentVOConverter INSTANCE = Mappers.getMapper(PaymentVOConverter.class);

    PaymentResponseVO toVO(PaymentResponse response);
}
