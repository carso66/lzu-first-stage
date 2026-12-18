package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import org.mapstruct.AfterMapping;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.factory.Mappers;

/**
 * 商品聚合根 → 商品响应 DTO 转换器（skus 复用 {@link SkuConverter}）。
 */
@Mapper(builder = @Builder(disableBuilder = true), uses = SkuConverter.class)
public interface ProductConverter {

    ProductConverter INSTANCE = Mappers.getMapper(ProductConverter.class);

    /**
     * Product → ProductResponse。skus 走 {@link SkuConverter#toResponse}；
     * status（ProductStatus→String）由 {@link #fillStatus} 填充。
     */
    @Mapping(target = "status", ignore = true)
    ProductResponse toResponse(Product product);

    @AfterMapping
    default void fillStatus(Product product, @MappingTarget ProductResponse response) {
        response.setStatus(product.getStatus() == null ? null : product.getStatus().name());
    }
}
