package com.xingyun.training.pay.application.converter;

import com.xingyun.training.pay.application.domain.response.payment.PaymentResponseVO;
import com.xingyun.training.pay.client.domain.response.payment.PaymentResponse;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

/**
 * <p> @description 将支付单转换为 HTTP 响应 VO。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface PaymentVOConverter {

    /** 静态转换器实例。 */
    PaymentVOConverter INSTANCE = Mappers.getMapper(PaymentVOConverter.class);

    /** 转换支付单响应。 */
    PaymentResponseVO toVO(PaymentResponse response);
}
