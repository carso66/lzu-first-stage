package com.xingyun.training.pay.infrastructure.repository.order;

import com.xingyun.training.pay.domain.model.order.Order;
import com.xingyun.training.pay.domain.model.order.OrderItem;

/**
 * 订单主表/明细表持久化对象与领域对象之间的转换器（第 5 步仅定义接口）。
 *
 * <p>本步只声明方法签名：暂不加 {@code @Mapper}、不声明 {@code INSTANCE}、不生成实现；
 * 第 7 步再使用 MapStruct 提供实现。枚举名、时间/版本字段的显式映射由实现负责。
 * 一个 Order 聚合对应 orders 一行和 order_item 多行：OrderPO 不包含 items，
 * 这里分别转换主对象和单条明细，聚合的 items 由仓储读取后组装。
 */
public interface OrderPOConverter {
    /** 订单领域对象 → orders 行对象（忽略 items 聚合字段）。 */
    OrderPO toPO(Order order);

    /** orders 行对象 → 订单领域对象（不在此处组装 items）。 */
    Order toDomain(OrderPO orderPO);

    /** 订单明细领域对象 → order_item 行对象。 */
    OrderItemPO toPO(OrderItem orderItem);

    /** order_item 行对象 → 订单明细领域对象。 */
    OrderItem toDomain(OrderItemPO orderItemPO);
}
