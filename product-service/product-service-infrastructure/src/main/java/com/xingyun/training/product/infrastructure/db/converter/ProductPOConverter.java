package com.xingyun.training.product.infrastructure.db.converter;

import com.fasterxml.jackson.core.type.TypeReference;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.model.product.Product;
import com.xingyun.training.product.infrastructure.db.entity.ProductPO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.mapstruct.factory.Mappers;

import java.util.Map;

@Mapper
public interface ProductPOConverter {
    ProductPOConverter INSTANCE = Mappers.getMapper(ProductPOConverter.class);

    @Mapping(target = "attributes", source = "attributes", qualifiedByName = "writeAttributes")
    @Mapping(target = "status", source = "status", qualifiedByName = "writeStatus")
    ProductPO toPO(Product source);

    @Mapping(target = "attributes", source = "attributes", qualifiedByName = "readAttributes")
    @Mapping(target = "status", source = "status", qualifiedByName = "readStatus")
    @Mapping(target = "skus", ignore = true)
    Product toDomain(ProductPO source);

    @Named("writeAttributes")
    default String writeAttributes(Map<String, String> value) {
        return value == null ? null : JsonCodec.write(value);
    }

    @Named("readAttributes")
    default Map<String, String> readAttributes(String value) {
        return value == null ? Map.of() : JsonCodec.read(value, new TypeReference<>() {});
    }

    @Named("writeStatus")
    default String writeStatus(ProductStatus status) {
        return status == null ? null : status.name();
    }

    @Named("readStatus")
    default ProductStatus readStatus(String status) {
        return status == null ? null : ProductStatus.valueOf(status);
    }
}
