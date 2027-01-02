package com.xingyun.training.pay.application.converter;

import com.xingyun.training.pay.client.response.OrderItemResponse;
import com.xingyun.training.pay.client.response.OrderResponse;
import com.xingyun.training.pay.common.enums.order.OrderStatus;
import com.xingyun.training.pay.domain.aggregate.order.entity.OrderItem;
import com.xingyun.training.pay.domain.aggregate.order.root.Order;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

/**
 * <p> @description 订单对象转换器：Domain -> Response。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface OrderConverter {

    OrderConverter INSTANCE = Mappers.getMapper(OrderConverter.class);

    OrderResponse toResponse(Order order);

    OrderItemResponse toItemResponse(OrderItem item);

    default String map(OrderStatus status) {
        return status == null ? null : status.name();
    }
}
