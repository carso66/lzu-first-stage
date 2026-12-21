package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.common.enums.product.CommonStatusEnum;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.valueobject.Price;
import com.xingyun.training.product.domain.aggregate.product.valueobject.Stock;
import com.xingyun.training.product.infrastructure.db.entity.SkuPO;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

/**
 * <p> @description SKU Domain 与 PO 转换器（MapStruct 静态实例）。
 *
 * @author : 李松岩
 * @date : 2026-12-17
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface SkuPOConverter {

    /** 静态转换器实例，直接通过 INSTANCE 使用，不交给 Spring 注入。 */
    SkuPOConverter INSTANCE = Mappers.getMapper(SkuPOConverter.class);

    /** 领域实体转换为持久化对象。 */
    SkuPO toPO(Sku sku);

    /** 持久化对象转换为领域实体。 */
    Sku toDomain(SkuPO po);

    /** 将单价值对象转换为整数分。 */
    default Long fromPrice(Price price) {
        return price == null ? null : price.getCents();
    }

    /** 将整数分转换为单价值对象。 */
    default Price toPrice(Long cents) {
        return cents == null ? null : Price.of(cents);
    }

    /** 将库存值对象转换为整型件数。 */
    default Integer fromStock(Stock stock) {
        return stock == null ? null : stock.getQuantity();
    }

    /** 将整型件数转换为库存值对象。 */
    default Stock toStock(Integer quantity) {
        return quantity == null ? null : Stock.of(quantity);
    }

    /** 将启停状态枚举转换为整型状态码。 */
    default Integer fromStatus(CommonStatusEnum status) {
        return status == null ? null : status.getCode();
    }

    /** 将整型状态码转换为启停状态枚举。 */
    default CommonStatusEnum toStatus(Integer code) {
        return code == null ? null : CommonStatusEnum.from(code);
    }
}
