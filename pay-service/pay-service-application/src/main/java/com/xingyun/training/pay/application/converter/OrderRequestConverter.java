package com.xingyun.training.pay.application.converter;

import com.xingyun.training.pay.application.domain.request.order.CreateOrderRequestVO;
import com.xingyun.training.pay.application.domain.request.order.OrderItemRequestVO;
import com.xingyun.training.pay.client.request.CreateOrderRequest;
import com.xingyun.training.pay.client.request.OrderItemRequest;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

/**
 * <p> @description 订单请求转换器：VO → Request。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface OrderRequestConverter {
    OrderRequestConverter INSTANCE = Mappers.getMapper(OrderRequestConverter.class);

    CreateOrderRequest toRequest(CreateOrderRequestVO vo);

    OrderItemRequest toRequest(OrderItemRequestVO vo);
}
