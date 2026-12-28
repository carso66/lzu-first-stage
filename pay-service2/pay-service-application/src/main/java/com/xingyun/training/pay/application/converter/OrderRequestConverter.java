package com.xingyun.training.pay.application.converter;

import com.xingyun.training.pay.application.domain.request.order.CreateOrderRequestVO;
import com.xingyun.training.pay.application.domain.request.order.OrderItemRequestVO;
import com.xingyun.training.pay.client.domain.request.order.CreateOrderRequest;
import com.xingyun.training.pay.client.domain.request.order.OrderItemRequest;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

/**
 * <p> @description 将下单请求 VO 转换为客户端契约参数。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface OrderRequestConverter {

    /** 静态转换器实例。 */
    OrderRequestConverter INSTANCE = Mappers.getMapper(OrderRequestConverter.class);

    /** 转换请求。 */
    CreateOrderRequest toRequest(CreateOrderRequestVO request);

    /** 转换单项购买明细。 */
    OrderItemRequest toItemRequest(OrderItemRequestVO item);
}
