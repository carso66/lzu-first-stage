package com.xingyun.training.pay.application.converter;

import com.xingyun.training.pay.application.domain.request.payment.CreatePaymentRequestVO;
import com.xingyun.training.pay.client.request.CreatePaymentRequest;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

/**
 * <p> @description 支付请求转换器：VO → Request。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface PaymentRequestConverter {
    PaymentRequestConverter INSTANCE = Mappers.getMapper(PaymentRequestConverter.class);

    CreatePaymentRequest toRequest(CreatePaymentRequestVO vo);
}
