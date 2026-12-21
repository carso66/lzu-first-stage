package com.xingyun.training.product.infrastructure.db.converter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xingyun.training.product.common.enums.product.ProductStatus;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import com.xingyun.training.product.infrastructure.db.entity.ProductPO;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

import java.util.Map;

/**
 * <p> @description 商品 Domain <-> PO 转换器（MapStruct）。
 * <p> attributes 键值与 JSON 字符串、状态枚举与字符串通过 default 方法转换；skus 不落 SPU 表。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface ProductPOConverter {

    ProductPOConverter INSTANCE = Mappers.getMapper(ProductPOConverter.class);

    ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    ProductPO toPO(Product product);

    @Mapping(target = "skus", ignore = true)
    Product toDomain(ProductPO po);

    default String fromStatus(ProductStatus status) {
        return status == null ? null : status.name();
    }

    default ProductStatus toStatus(String status) {
        return status == null ? null : ProductStatus.valueOf(status);
    }

    default String toAttributesJson(Map<String, String> attributes) {
        if (attributes == null) {
            return null;
        }
        try {
            return OBJECT_MAPPER.writeValueAsString(attributes);
        } catch (JsonProcessingException e) {
            throw new BizException(ProductServiceErrorCode.INTERNAL_ERROR);
        }
    }

    default Map<String, String> toAttributesMap(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return OBJECT_MAPPER.readValue(json, new TypeReference<Map<String, String>>() {});
        } catch (JsonProcessingException e) {
            throw new BizException(ProductServiceErrorCode.INTERNAL_ERROR);
        }
    }
}
