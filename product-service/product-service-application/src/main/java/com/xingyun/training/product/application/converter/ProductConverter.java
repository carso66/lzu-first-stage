package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.client.response.SkuResponse;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.model.product.Product;
import com.xingyun.training.product.domain.model.product.Sku;
import org.mapstruct.AfterMapping;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * 商品 Domain -> Response 转换器（MapStruct 静态 INSTANCE），派生 SKU 可售状态。
 */
@Mapper(builder = @Builder(disableBuilder = true))
public interface ProductConverter {

    ProductConverter INSTANCE = Mappers.getMapper(ProductConverter.class);

    @Mapping(target = "skus", source = "skus")
    ProductResponse toResponse(Product product);

    default String statusToName(ProductStatus status) {
        return status == null ? null : status.name();
    }

    @Mapping(target = "price", source = "price.cents")
    @Mapping(target = "stock", source = "stock.quantity")
    @Mapping(target = "productStatus", ignore = true)
    @Mapping(target = "available", ignore = true)
    SkuResponse toSkuResponse(Sku sku);

    /** 补齐单个 SKU 的所属商品状态与派生可售状态。 */
    default SkuResponse toSkuResponse(Sku sku, Product product) {
        if (sku == null) {
            return null;
        }
        SkuResponse response = toSkuResponse(sku);
        ProductStatus status = product == null ? null : product.getStatus();
        response.setProductStatus(status == null ? null : status.name());
        response.setAvailable(status == ProductStatus.ON
                && sku.getStatus() != null && sku.getStatus() == 1
                && sku.getStock() != null && sku.getStock().getQuantity() > 0);
        return response;
    }

    /** 补齐商品详情中各 SKU 的所属商品状态与派生可售状态。 */
    @AfterMapping
    default void fillSkuAvailability(Product product, @MappingTarget ProductResponse response) {
        List<Sku> skus = product.getSkus();
        List<SkuResponse> responses = response.getSkus();
        if (skus == null || responses == null) {
            return;
        }
        for (int i = 0; i < skus.size() && i < responses.size(); i++) {
            Sku sku = skus.get(i);
            SkuResponse skuResponse = responses.get(i);
            if (sku == null || skuResponse == null) {
                continue;
            }
            ProductStatus status = product.getStatus();
            skuResponse.setProductStatus(status == null ? null : status.name());
            skuResponse.setAvailable(status == ProductStatus.ON
                    && sku.getStatus() != null && sku.getStatus() == 1
                    && sku.getStock() != null && sku.getStock().getQuantity() > 0);
        }
    }
}
