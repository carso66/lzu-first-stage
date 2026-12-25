package com.xingyun.training.pay.application.converter;

import com.xingyun.training.pay.application.domain.request.order.CreateOrderRequestVO;
import com.xingyun.training.pay.application.domain.request.order.OrderItemRequestVO;
import com.xingyun.training.pay.client.request.CreateOrderRequest;
import com.xingyun.training.pay.client.request.OrderItemRequest;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;
import org.mapstruct.factory.Mappers;

/**
 * 订单 HTTP 请求 VO 转 client 契约，仅复制数据，不设置默认值或执行业务规则。
 */
@Mapper(builder = @Builder(disableBuilder = true), unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface OrderRequestConverter {

    /** 编译期生成的静态转换器实例，不依赖 Spring 注入。 */
    OrderRequestConverter INSTANCE = Mappers.getMapper(OrderRequestConverter.class);

    /** 复制订单主请求及全部明细，保留 null 列表供 Controller 校验。 */
    CreateOrderRequest toRequest(CreateOrderRequestVO vo);

    /** 复制单个明细的 skuId 与 quantity。 */
    OrderItemRequest toItemRequest(OrderItemRequestVO vo);
}
