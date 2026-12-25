package com.xingyun.training.pay.infrastructure.db.converter;

import com.xingyun.training.pay.domain.aggregate.order.entity.OrderItem;
import com.xingyun.training.pay.infrastructure.db.entity.OrderItemPO;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

/**
 * <p> @description 转换订单明细和成交快照。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface OrderItemPOConverter {

    /** 静态转换器实例。 */
    OrderItemPOConverter INSTANCE = Mappers.getMapper(OrderItemPOConverter.class);

    /** 转换明细 PO，所属订单号由仓储从聚合根取得。 */
    @Mapping(target = "orderNo", ignore = true)
    OrderItemPO toPO(OrderItem item);

    /** 将明细 PO 恢复为成交快照。 */
    OrderItem toDomain(OrderItemPO po);
}
