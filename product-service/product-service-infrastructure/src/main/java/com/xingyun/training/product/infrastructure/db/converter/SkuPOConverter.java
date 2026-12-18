package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.domain.model.product.Sku;
import com.xingyun.training.product.domain.model.product.valueobject.Price;
import com.xingyun.training.product.domain.model.product.valueobject.Stock;
import com.xingyun.training.product.infrastructure.db.entity.SkuPO;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

/**
 * SKU领域对象与数据库对象转换器。
 */
@Mapper(builder = @Builder(disableBuilder = true))
public interface SkuPOConverter {

    SkuPOConverter INSTANCE =
            Mappers.getMapper(SkuPOConverter.class);

    /** 领域对象转换为数据库对象 */
    SkuPO toPO(Sku sku);

    /** 数据库对象转换为领域对象 */
    Sku toDomain(SkuPO po);

    /** Price转换为Long */
    default Long fromPrice(Price price) {
        return price == null ? null : price.getValue();
    }

    /** Long转换为Price */
    default Price toPrice(Long value) {
        return value == null ? null : Price.of(value);
    }

    /** Stock转换为Integer */
    default Integer fromStock(Stock stock) {
        return stock == null ? null : stock.getValue();
    }

    /** Integer转换为Stock */
    default Stock toStock(Integer value) {
        return value == null ? null : Stock.of(value);
    }
}