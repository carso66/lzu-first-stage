package com.xingyun.training.pay.infrastructure.db.converter;

import com.xingyun.training.pay.common.enums.order.OrderStatus;
import com.xingyun.training.pay.domain.aggregate.order.root.Order;
import com.xingyun.training.pay.infrastructure.db.entity.OrderPO;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

/**
 * <p> @description 订单聚合根与订单表 PO 的 MapStruct 转换器。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface OrderPOConverter {

    OrderPOConverter INSTANCE = Mappers.getMapper(OrderPOConverter.class);

    OrderPO toPO(Order order);

    @Mapping(target = "items", ignore = true)
    Order toDomain(OrderPO po);

    default String fromStatus(OrderStatus status) {
        return status == null ? null : status.name();
    }

    default OrderStatus toStatus(String status) {
        return status == null ? null : OrderStatus.from(status);
    }
}
