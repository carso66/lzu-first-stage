package com.xingyun.training.pay.infrastructure.db.converter;

import com.xingyun.training.pay.domain.aggregate.order.entity.OrderItem;
import com.xingyun.training.pay.infrastructure.db.entity.OrderItemPO;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

/**
 * <p> @description 订单明细实体与订单明细表 PO 的 MapStruct 转换器。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface OrderItemPOConverter {

    OrderItemPOConverter INSTANCE = Mappers.getMapper(OrderItemPOConverter.class);

    OrderItemPO toPO(OrderItem item);

    OrderItem toDomain(OrderItemPO po);
}
