package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.client.response.SkuResponse;
import com.xingyun.training.product.common.domain.dto.sku.SkuDTO;
import com.xingyun.training.product.domain.model.product.Product;
import com.xingyun.training.product.domain.model.product.Sku;
import com.xingyun.training.product.domain.model.product.valueobject.Price;
import com.xingyun.training.product.domain.model.product.valueobject.Stock;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

@Mapper
public interface ProductConverter {
    ProductConverter INSTANCE = Mappers.getMapper(ProductConverter.class);

    ProductResponse toResponse(Product product);

    SkuDTO toSkuDTO(Sku sku);

    SkuResponse toSkuResponse(Sku sku);

    default Long toCents(Price price) {
        return price == null ? null : price.getValue();
    }

    default Integer toUnits(Stock stock) {
        return stock == null ? null : stock.getValue();
    }
}
