package com.xingyun.training.pay.infrastructure.db.converter;

import com.xingyun.training.pay.common.enums.order.OrderStatusEnum;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.domain.aggregate.order.root.Order;
import com.xingyun.training.pay.infrastructure.db.entity.OrderPO;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;
import org.mapstruct.factory.Mappers;

/**
 * 订单主表转换器；明细由仓储批量读取后回填，不作为表字段转换。
 * @author 郭子杰
 * @date 2026-12-25
 */
@Mapper(builder = @Builder(disableBuilder = true), unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface OrderPOConverter {

    /** 编译期生成的静态转换实例，无需Spring容器。 */
    OrderPOConverter INSTANCE = Mappers.getMapper(OrderPOConverter.class);

    /** 将订单主记录字段转为PO。 */
    OrderPO toPO(Order order);

    /** 将主表转为领域对象，items由仓储组装。 */
    @Mapping(target = "items", ignore = true)
    Order toDomain(OrderPO po);

    /** 枚举写入名称；null保持null，由保存入口检查必填。 */
    default String fromStatus(OrderStatusEnum status) {
        return status == null ? null : status.name();
    }

    /** 数据库未知状态是内部数据错误，而不是客户端参数错误。 */
    default OrderStatusEnum toStatus(String value) {
        if (value == null) {
            return null;
        }
        try {
            return OrderStatusEnum.valueOf(value);
        } catch (IllegalArgumentException exception) {
            BizException error = new BizException(PayServiceErrorCode.INTERNAL_ERROR);
            error.initCause(exception);
            throw error;
        }
    }
}
