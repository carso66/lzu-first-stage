package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.domain.model.product.Price;
import com.xingyun.training.product.domain.model.product.Sku;
import com.xingyun.training.product.domain.model.product.Stock;
import com.xingyun.training.product.infrastructure.db.entity.SkuPO;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

/**
 * SKU Domain <-> PO 转换器（MapStruct 静态 INSTANCE，显式包装与解包值对象）。
 */
@Mapper(builder = @Builder(disableBuilder = true))
public interface SkuPOConverter {

    SkuPOConverter INSTANCE = Mappers.getMapper(SkuPOConverter.class);

    SkuPO toPO(Sku sku);

    Sku toDomain(SkuPO po);

    default Long priceToCents(Price price) {
        return price == null ? null : price.getCents();
    }

    default Price centsToPrice(Long cents) {
        return cents == null ? null : Price.of(cents);
    }

    default Integer stockToQuantity(Stock stock) {
        return stock == null ? null : stock.getQuantity();
    }

    default Stock quantityToStock(Integer quantity) {
        return quantity == null ? null : Stock.of(quantity);
    }
}
