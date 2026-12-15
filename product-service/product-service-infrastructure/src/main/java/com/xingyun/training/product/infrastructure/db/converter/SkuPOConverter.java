package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.valueobject.Price;
import com.xingyun.training.product.domain.aggregate.product.valueobject.Stock;
import com.xingyun.training.product.infrastructure.db.entity.SkuPO;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

/**
 * <p> @description SKU Domain <-> PO 转换器；价格/库存值对象与 Long/Integer 在 default 方法里转换。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface SkuPOConverter {

    /** 静态转换器实例。 */
    SkuPOConverter INSTANCE = Mappers.getMapper(SkuPOConverter.class);

    /** 转换为 PO。 */
    SkuPO toPO(Sku sku);

    /** 转换为领域对象。 */
    Sku toDomain(SkuPO po);

    /** 价格值对象转分。 */
    default Long fromPrice(Price price) {
        return price == null ? null : price.getValue();
    }

    /** 分转价格值对象（非法金额在值对象处抛 PRICE_INVALID）。 */
    default Price toPrice(Long value) {
        return value == null ? null : Price.of(value);
    }

    /** 库存值对象转整数。 */
    default Integer fromStock(Stock stock) {
        return stock == null ? null : stock.getValue();
    }

    /** 整数转库存值对象。 */
    default Stock toStock(Integer value) {
        return value == null ? null : Stock.of(value);
    }
}
