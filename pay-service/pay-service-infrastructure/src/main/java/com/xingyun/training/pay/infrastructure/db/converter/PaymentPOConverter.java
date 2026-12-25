package com.xingyun.training.pay.infrastructure.db.converter;

import com.xingyun.training.pay.common.api.ErrorCode;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.model.PaymentStatus;
import com.xingyun.training.pay.domain.model.payment.Payment;
import com.xingyun.training.pay.infrastructure.db.entity.PaymentPO;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;
import org.mapstruct.factory.Mappers;

/**
 * 支付单聚合与支付表记录的转换器。
 * <p>W3 本轮第 7 步新增。
 *
 * @author 唐荣君
 * @date 2026-12-25
 */
@Mapper(builder = @Builder(disableBuilder = true), unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface PaymentPOConverter {

    /** MapStruct 生成的静态转换器实例。 */
    PaymentPOConverter INSTANCE = Mappers.getMapper(PaymentPOConverter.class);

    /**
     * 将支付单转换为持久化记录。
     *
     * @param payment 支付单聚合
     * @return 对应的支付表记录，传入空值时返回空
     */
    PaymentPO toPO(Payment payment);

    /**
     * 将持久化记录还原为支付单。
     *
     * @param po 支付表记录
     * @return 对应的支付单，传入空值时返回空
     */
    Payment toDomain(PaymentPO po);

    /**
     * 解析库中的支付状态，无法识别的值按系统故障处理。
     *
     * @param text 库中保存的状态名称
     * @return 对应的支付状态
     * @throws BizException 状态名称无效时，错误码为 {@code INTERNAL_ERROR}
     */
    default PaymentStatus statusFromText(String text) {
        try {
            return PaymentStatus.from(text);
        } catch (BizException cause) {
            BizException invalidState = new BizException(ErrorCode.INTERNAL_ERROR);
            invalidState.initCause(cause);
            throw invalidState;
        }
    }
}
