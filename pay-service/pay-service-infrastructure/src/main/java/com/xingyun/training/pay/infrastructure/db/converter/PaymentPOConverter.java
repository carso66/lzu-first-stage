package com.xingyun.training.pay.infrastructure.db.converter;

import com.xingyun.training.pay.common.enums.payment.PaymentStatusEnum;
import com.xingyun.training.pay.domain.aggregate.payment.entity.PaymentInfo;
import com.xingyun.training.pay.domain.aggregate.payment.root.Payment;
import com.xingyun.training.pay.infrastructure.db.entity.PaymentPO;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

/**
 * <p> @description 转换支付聚合和支付单持久化对象。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface PaymentPOConverter {

    /** 静态转换器实例。 */
    PaymentPOConverter INSTANCE = Mappers.getMapper(PaymentPOConverter.class);

    /** 将支付单信息展开为 PO。 */
    @Mapping(target = ".", source = "paymentInfo")
    PaymentPO toPO(Payment payment);

    /** 将 PO 恢复为支付聚合。 */
    @Mapping(target = "paymentInfo", source = ".")
    Payment toDomain(PaymentPO po);

    /** 从持久化记录恢复支付单信息。 */
    PaymentInfo toPaymentInfo(PaymentPO po);

    /** 读取支付状态编码。 */
    default PaymentStatusEnum toPaymentStatus(String code) {
        return PaymentStatusEnum.from(code);
    }

    /** 将支付状态写为契约编码。 */
    default String fromPaymentStatus(PaymentStatusEnum status) {
        return status == null ? null : status.getCode();
    }
}
