package com.xingyun.training.pay.application.converter;

import com.xingyun.training.pay.application.domain.response.order.OrderItemResponseVO;
import com.xingyun.training.pay.application.domain.response.order.OrderResponseVO;
import com.xingyun.training.pay.client.domain.response.order.OrderItemResponse;
import com.xingyun.training.pay.client.domain.response.order.OrderResponse;
import com.xingyun.training.pay.common.domain.dto.PageResult;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * <p> @description 将订单及成交快照转换为 HTTP 响应 VO。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface OrderVOConverter {

    /** 静态转换器实例。 */
    OrderVOConverter INSTANCE = Mappers.getMapper(OrderVOConverter.class);

    /** 转换订单响应。 */
    OrderResponseVO toVO(OrderResponse response);

    /** 转换单条成交明细。 */
    OrderItemResponseVO toItemVO(OrderItemResponse item);

    /** 转换订单分页，保留分页信息。 */
    PageResult<OrderResponseVO> toPageVO(PageResult<OrderResponse> response);

    /** 转换当前页的订单列表。 */
    List<OrderResponseVO> toOrderVOs(List<OrderResponse> orders);
}
