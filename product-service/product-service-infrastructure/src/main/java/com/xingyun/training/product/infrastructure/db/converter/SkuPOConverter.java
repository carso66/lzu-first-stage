package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.domain.model.product.Sku;
import com.xingyun.training.product.domain.model.product.valueobject.Price;
import com.xingyun.training.product.domain.model.product.valueobject.Stock;
import com.xingyun.training.product.infrastructure.db.entity.SkuPO;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

/** 转换 SKU 的数据库记录，价格统一使用分。 */
@Mapper(builder = @Builder(disableBuilder = true))
public interface SkuPOConverter {
    SkuPOConverter INSTANCE = Mappers.getMapper(SkuPOConverter.class);

    /** 保存前把价格和库存拆成数值。 */
    SkuPO toPO(Sku sku);

    /** 读库后用值对象恢复价格和库存。 */
    Sku toDomain(SkuPO po);

    default Long cents(Price price) { return price == null ? null : price.cents(); }

    default Integer quantity(Stock stock) { return stock == null ? null : stock.quantity(); }

    default Price price(Long cents) { return cents == null ? null : new Price(cents); }

    default Stock stock(Integer quantity) { return quantity == null ? null : new Stock(quantity); }
}
