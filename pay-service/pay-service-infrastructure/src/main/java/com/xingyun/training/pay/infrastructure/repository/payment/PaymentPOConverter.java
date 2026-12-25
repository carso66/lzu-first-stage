package com.xingyun.training.pay.infrastructure.repository.payment;

import com.xingyun.training.pay.common.api.ErrorCode;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.model.PaymentStatus;
import com.xingyun.training.pay.domain.model.payment.Payment;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.mapstruct.ReportingPolicy;
import org.mapstruct.factory.Mappers;

/**
 * 支付单持久化对象与领域对象之间的转换器。
 *
 * 枚举在数据库存名称文本，转换时显式处理；金额、时间与版本字段按同名属性映射。
 */
@Mapper(builder = @Builder(disableBuilder = true), unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface PaymentPOConverter {
    /** 编译期生成静态实现，不注册为 Spring Bean。 */
    PaymentPOConverter INSTANCE = Mappers.getMapper(PaymentPOConverter.class);

    /** 支付单领域对象 → payment 行对象。 */
    @Mapping(target = "status", source = "status", qualifiedByName = "paymentStatusToText")
    PaymentPO toPO(Payment payment);

    /** payment 行对象 → 支付单领域对象。 */
    @Mapping(target = "status", source = "status", qualifiedByName = "paymentStatusFromText")
    Payment toDomain(PaymentPO paymentPO);

    /** 领域对象的状态必须存在；缺失状态属于内部错误，不能用数据库默认值掩盖。 */
    @Named("paymentStatusToText")
    default String toStatusText(PaymentStatus status) {
        if (status == null) {
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }
        return status.name();
    }

    /** 数据库中的空、未知或大小写错误状态都是内部数据异常，不默认成任何业务状态。 */
    @Named("paymentStatusFromText")
    default PaymentStatus toStatus(String text) {
        if (text == null) {
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }
        try {
            return PaymentStatus.valueOf(text);
        } catch (IllegalArgumentException exception) {
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }
    }
}
