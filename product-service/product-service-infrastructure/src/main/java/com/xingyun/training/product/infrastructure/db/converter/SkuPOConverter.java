package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.domain.model.product.Price;
import com.xingyun.training.product.domain.model.product.Sku;
import com.xingyun.training.product.domain.model.product.Stock;
import com.xingyun.training.product.infrastructure.db.entity.SkuPO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.mapstruct.factory.Mappers;

@Mapper
public interface SkuPOConverter {
    SkuPOConverter INSTANCE = Mappers.getMapper(SkuPOConverter.class);

    @Mapping(target = "price", source = "price", qualifiedByName = "priceValue")
    @Mapping(target = "stock", source = "stock", qualifiedByName = "stockValue")
    SkuPO toPO(Sku source);

    @Mapping(target = "price", source = "price", qualifiedByName = "priceObject")
    @Mapping(target = "stock", source = "stock", qualifiedByName = "stockObject")
    Sku toDomain(SkuPO source);

    @Named("priceValue")
    default Long priceValue(Price value) {
        return value == null ? null : value.cents();
    }

    @Named("stockValue")
    default Integer stockValue(Stock value) {
        return value == null ? null : value.quantity();
    }

    @Named("priceObject")
    default Price priceObject(Long value) {
        return value == null ? null : new Price(value);
    }

    @Named("stockObject")
    default Stock stockObject(Integer value) {
        return value == null ? null : new Stock(value);
    }
}
