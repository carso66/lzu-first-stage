package com.xingyun.training.pay.application.converter;

import com.xingyun.training.pay.application.domain.request.payment.CreatePaymentRequestVO;
import com.xingyun.training.pay.client.request.CreatePaymentRequest;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;
import org.mapstruct.factory.Mappers;

/**
 * 支付 HTTP 请求 VO 转 client 契约；channel 原样传递，不在入口层丢弃或改写。
 */
@Mapper(builder = @Builder(disableBuilder = true), unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface PaymentRequestConverter {

    /** 编译期生成的静态转换器实例。 */
    PaymentRequestConverter INSTANCE = Mappers.getMapper(PaymentRequestConverter.class);

    /** 复制 orderNo 与 channel。 */
    CreatePaymentRequest toRequest(CreatePaymentRequestVO vo);
}
