package com.xingyun.training.pay.infrastructure.repository.order;

import com.xingyun.training.pay.common.api.ErrorCode;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.model.OrderStatus;
import com.xingyun.training.pay.domain.model.order.Order;
import com.xingyun.training.pay.domain.model.order.OrderItem;
import org.mapstruct.AfterMapping;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.Named;
import org.mapstruct.ReportingPolicy;
import org.mapstruct.factory.Mappers;

import java.util.ArrayList;

/**
 * 订单主表/明细表持久化对象与领域对象之间的转换器。
 *
 * 一个 Order 聚合对应 orders 一行和 order_item 多行：OrderPO 不包含 items，
 * 这里分别转换主对象和单条明细，聚合的 items 由仓储读取后组装。
 */
@Mapper(builder = @Builder(disableBuilder = true), unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface OrderPOConverter {
    /** 编译期生成静态实现，不注册为 Spring Bean。 */
    OrderPOConverter INSTANCE = Mappers.getMapper(OrderPOConverter.class);

    /** 订单领域对象 → orders 行对象（忽略 items 聚合字段）。 */
    @Mapping(target = "status", source = "status", qualifiedByName = "orderStatusToText")
    OrderPO toPO(Order order);

    /** orders 行对象 → 订单领域对象（不在此处组装 items）。 */
    @Mapping(target = "status", source = "status", qualifiedByName = "orderStatusFromText")
    @Mapping(target = "items", ignore = true)
    Order toDomain(OrderPO orderPO);

    /** 主表转换不携带明细，先放独立空列表；仓储加载明细后再整体替换。 */
    @AfterMapping
    default void initializeItems(@MappingTarget Order order) {
        order.setItems(new ArrayList<>());
    }

    /** 订单明细领域对象 → order_item 行对象。 */
    OrderItemPO toPO(OrderItem orderItem);

    /** order_item 行对象 → 订单明细领域对象。 */
    OrderItem toDomain(OrderItemPO orderItemPO);

    /** 领域对象的状态必须存在；缺失状态属于内部错误，不能用数据库默认值掩盖。 */
    @Named("orderStatusToText")
    default String toStatusText(OrderStatus status) {
        if (status == null) {
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }
        return status.name();
    }

    /** 数据库中的空、未知或大小写错误状态都是内部数据异常，不默认成任何业务状态。 */
    @Named("orderStatusFromText")
    default OrderStatus toStatus(String text) {
        if (text == null) {
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }
        try {
            return OrderStatus.valueOf(text);
        } catch (IllegalArgumentException exception) {
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }
    }
}
