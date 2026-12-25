package com.xingyun.training.pay.infrastructure.db.converter;

import com.xingyun.training.pay.domain.model.order.OrderItem;
import com.xingyun.training.pay.infrastructure.db.entity.OrderItemPO;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;
import org.mapstruct.factory.Mappers;

/**
 * 订单明细快照与明细表记录的转换器。
 * <p>W3 本轮第 7 步新增。
 *
 * @author 唐荣君
 * @date 2026-12-25
 */
@Mapper(builder = @Builder(disableBuilder = true), unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface OrderItemPOConverter {

    /** MapStruct 生成的静态转换器实例。 */
    OrderItemPOConverter INSTANCE = Mappers.getMapper(OrderItemPOConverter.class);

    /**
     * 将明细快照转换为带订单号的持久化记录。
     *
     * @param item 订单明细快照
     * @param orderNo 明细所属订单号
     * @return 明细表记录，两个入参都为空时返回空
     */
    @Mapping(target = "orderNo", source = "orderNo")
    OrderItemPO toPO(OrderItem item, String orderNo);

    /**
     * 将明细表记录还原为成交快照。
     *
     * @param po 明细表记录
     * @return 对应的明细快照，传入空值时返回空
     */
    OrderItem toDomain(OrderItemPO po);
}
