package com.xingyun.training.pay.application.converter;

import com.xingyun.training.pay.application.domain.response.order.OrderItemResponseVO;
import com.xingyun.training.pay.application.domain.response.order.OrderResponseVO;
import com.xingyun.training.pay.client.response.OrderItemResponse;
import com.xingyun.training.pay.client.response.OrderResponse;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

/**
 * <p> @description 订单响应转换器：Response → VO。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface OrderVOConverter {
    OrderVOConverter INSTANCE = Mappers.getMapper(OrderVOConverter.class);

    OrderResponseVO toVO(OrderResponse response);

    OrderItemResponseVO toVO(OrderItemResponse response);
}
