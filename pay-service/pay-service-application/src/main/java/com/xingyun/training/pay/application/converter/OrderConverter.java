package com.xingyun.training.pay.application.converter;

import com.xingyun.training.pay.client.domain.response.order.OrderItemResponse;
import com.xingyun.training.pay.client.domain.response.order.OrderResponse;
import com.xingyun.training.pay.common.enums.order.OrderStatusEnum;
import com.xingyun.training.pay.domain.aggregate.order.entity.OrderItem;
import com.xingyun.training.pay.domain.aggregate.order.root.Order;
import org.mapstruct.Builder;
import org.mapstruct.IterableMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.NullValueMappingStrategy;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * <p> @description 将订单及成交快照转换为应用响应。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface OrderConverter {

    /** 静态转换器实例。 */
    OrderConverter INSTANCE = Mappers.getMapper(OrderConverter.class);

    /** 展开订单信息并转换成交快照。 */
    @Mapping(target = ".", source = "orderInfo")
    OrderResponse toResponse(Order order);

    /** 转换一条成交快照。 */
    OrderItemResponse toItemResponse(OrderItem item);

    /** 转换成交明细，缺省时返回空列表。 */
    @IterableMapping(nullValueMappingStrategy = NullValueMappingStrategy.RETURN_DEFAULT)
    List<OrderItemResponse> toItemResponses(List<OrderItem> items);

    /** 读取对外订单状态编码。 */
    default String toStatusCode(OrderStatusEnum status) {
        return status == null ? null : status.getCode();
    }
}
