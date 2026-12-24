package com.xingyun.training.pay.application.converter;

import com.xingyun.training.pay.application.domain.request.payment.CreatePaymentRequestVO;
import com.xingyun.training.pay.client.domain.request.payment.CreatePaymentRequest;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

/**
 * <p> @description 将发起支付请求 VO 转换为客户端契约参数。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface PaymentRequestConverter {

    /** 静态转换器实例。 */
    PaymentRequestConverter INSTANCE = Mappers.getMapper(PaymentRequestConverter.class);

    /** 转换请求。 */
    CreatePaymentRequest toRequest(CreatePaymentRequestVO request);
}
