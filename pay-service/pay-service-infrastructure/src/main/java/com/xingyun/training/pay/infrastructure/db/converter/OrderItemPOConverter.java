package com.xingyun.training.pay.infrastructure.db.converter;

import com.xingyun.training.pay.domain.aggregate.order.entity.OrderItem;
import com.xingyun.training.pay.infrastructure.db.entity.OrderItemPO;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;
import org.mapstruct.factory.Mappers;

/**
 * 成交快照转换器，orderNo由仓储取聚合根值填入，旧扣减编号null不作伪造。
 * @author 郭子杰
 * @date 2026-12-25
 */
@Mapper(builder = @Builder(disableBuilder = true), unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface OrderItemPOConverter {

    /** 静态转换实例。 */
    OrderItemPOConverter INSTANCE = Mappers.getMapper(OrderItemPOConverter.class);

    /** 转换全部成交快照与公共字段，归属订单号由仓储填写。 */
    @Mapping(target = "orderNo", ignore = true)
    OrderItemPO toPO(OrderItem item);

    /** 将明细PO转换成聚合内部实体。 */
    OrderItem toDomain(OrderItemPO po);
}
