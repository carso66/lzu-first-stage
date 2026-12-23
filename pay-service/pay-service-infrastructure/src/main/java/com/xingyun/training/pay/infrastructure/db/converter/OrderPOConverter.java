package com.xingyun.training.pay.infrastructure.db.converter;

import com.xingyun.training.pay.common.enums.order.OrderStatusEnum;
import com.xingyun.training.pay.common.enums.order.StockRestoreStatusEnum;
import com.xingyun.training.pay.domain.aggregate.order.entity.OrderInfo;
import com.xingyun.training.pay.domain.aggregate.order.root.Order;
import com.xingyun.training.pay.infrastructure.db.entity.OrderPO;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

/**
 * <p> @description 转换订单聚合的主记录，明细由仓储单独回填。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface OrderPOConverter {

    /** 静态转换器实例。 */
    OrderPOConverter INSTANCE = Mappers.getMapper(OrderPOConverter.class);

    /** 将订单主记录展开为 PO。 */
    @Mapping(target = ".", source = "orderInfo")
    OrderPO toPO(Order order);

    /** 恢复订单主记录，保留聚合的默认空明细列表。 */
    @Mapping(target = "orderInfo", source = ".")
    @Mapping(target = "items", ignore = true)
    Order toDomain(OrderPO po);

    /** 从主记录恢复订单信息。 */
    OrderInfo toOrderInfo(OrderPO po);

    /** 读取订单状态编码。 */
    default OrderStatusEnum toOrderStatus(String code) {
        return OrderStatusEnum.from(code);
    }

    /** 将订单状态写为契约编码。 */
    default String fromOrderStatus(OrderStatusEnum status) {
        return status == null ? null : status.getCode();
    }

    /** 读取回补状态编码。 */
    default StockRestoreStatusEnum toStockRestoreStatus(String code) {
        return StockRestoreStatusEnum.from(code);
    }

    /** 将回补状态写为契约编码。 */
    default String fromStockRestoreStatus(StockRestoreStatusEnum status) {
        return status == null ? null : status.getCode();
    }
}
