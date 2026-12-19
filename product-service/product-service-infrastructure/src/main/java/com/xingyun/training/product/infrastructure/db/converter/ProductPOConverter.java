package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.common.util.JsonUtils;
import com.xingyun.training.product.domain.model.product.Product;
import com.xingyun.training.product.infrastructure.db.entity.ProductPO;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.Map;

/**
 * 商品 Domain <-> PO 转换器（MapStruct 静态 INSTANCE，含 attributes JSON 与状态严格解析）。
 */
@Mapper(builder = @Builder(disableBuilder = true))
public interface ProductPOConverter {

    ProductPOConverter INSTANCE = Mappers.getMapper(ProductPOConverter.class);

    ProductPO toPO(Product product);

    @org.mapstruct.Mapping(target = "skus", ignore = true)
    Product toDomain(ProductPO po);

    default String statusToString(ProductStatus status) {
        return status == null ? null : status.name();
    }

    default ProductStatus stringToStatus(String status) {
        return status == null ? null : ProductStatus.from(status);
    }

    default String attributesToJson(Map<String, String> attributes) {
        return JsonUtils.toJson(attributes);
    }

    default Map<String, String> jsonToAttributes(String json) {
        return JsonUtils.toMap(json);
    }
}
