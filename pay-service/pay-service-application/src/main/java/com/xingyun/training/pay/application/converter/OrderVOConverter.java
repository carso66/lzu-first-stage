package com.xingyun.training.pay.application.converter;

import com.xingyun.training.pay.application.domain.response.order.OrderItemResponseVO;
import com.xingyun.training.pay.application.domain.response.order.OrderResponseVO;
import com.xingyun.training.pay.client.response.OrderItemResponse;
import com.xingyun.training.pay.client.response.OrderResponse;
import com.xingyun.training.pay.common.api.PageResult;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;
import org.mapstruct.factory.Mappers;

/**
 * 订单 client 响应转 HTTP VO，只做字段复制，不重新查询商品域或计算金额。
 */
@Mapper(builder = @Builder(disableBuilder = true), unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface OrderVOConverter {

    /** 编译期生成的静态转换器实例。 */
    OrderVOConverter INSTANCE = Mappers.getMapper(OrderVOConverter.class);

    /** 复制订单全部字段及明细快照。 */
    OrderResponseVO toVO(OrderResponse response);

    /** 复制单个明细快照，不修改名称、单价或小计。 */
    OrderItemResponseVO toItemVO(OrderItemResponse response);

    /** 复制分页元数据与每个订单，保持原始 list/total/page/size。 */
    PageResult<OrderResponseVO> toVOPage(PageResult<OrderResponse> response);
}
