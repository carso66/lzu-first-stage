package com.xingyun.training.pay.infrastructure.db.converter;

import com.xingyun.training.pay.common.api.ErrorCode;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.model.OrderStatus;
import com.xingyun.training.pay.domain.model.order.Order;
import com.xingyun.training.pay.infrastructure.db.entity.OrderPO;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;
import org.mapstruct.factory.Mappers;

/**
 * 订单聚合与订单主表记录的转换器。
 * <p>W3 本轮第 7 步新增。
 *
 * @author 唐荣君
 * @date 2026-12-25
 */
@Mapper(builder = @Builder(disableBuilder = true), unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface OrderPOConverter {

    /** MapStruct 生成的静态转换器实例。 */
    OrderPOConverter INSTANCE = Mappers.getMapper(OrderPOConverter.class);

    /**
     * 将订单转换为主表记录。
     *
     * @param order 订单聚合
     * @return 对应的主表记录，传入空值时返回空
     */
    OrderPO toPO(Order order);

    /**
     * 将主表记录转换为订单，明细由仓储另行读取和组装。
     *
     * @param po 主表记录
     * @return 对应的订单，传入空值时返回空
     */
    @Mapping(target = "items", ignore = true)
    Order toDomain(OrderPO po);

    /**
     * 解析库中的订单状态，无法识别的值按系统故障处理。
     *
     * @param text 库中保存的状态名称
     * @return 对应的订单状态
     * @throws BizException 状态名称无效时，错误码为 {@code INTERNAL_ERROR}
     */
    default OrderStatus statusFromText(String text) {
        try {
            return OrderStatus.from(text);
        } catch (BizException cause) {
            BizException invalidState = new BizException(ErrorCode.INTERNAL_ERROR);
            invalidState.initCause(cause);
            throw invalidState;
        }
    }
}
