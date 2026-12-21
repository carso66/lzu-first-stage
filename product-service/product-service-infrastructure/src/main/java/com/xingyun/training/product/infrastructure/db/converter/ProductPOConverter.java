package com.xingyun.training.product.infrastructure.db.converter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.model.product.Product;
import com.xingyun.training.product.infrastructure.db.entity.ProductPO;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

import java.util.Map;

/**
 * 商品领域对象与数据库对象转换器。
 */
@Mapper(builder = @Builder(disableBuilder = true))
public interface ProductPOConverter {

    ProductPOConverter INSTANCE =
            Mappers.getMapper(ProductPOConverter.class);

    ObjectMapper JSON = new ObjectMapper()
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);

    /** 领域对象转换为数据库对象 */
    ProductPO toPO(Product product);

    /** 数据库对象转换为领域对象 */
    @Mapping(target = "skus", ignore = true)
    Product toDomain(ProductPO po);

    /** 商品状态枚举转换为字符串 */
    default String fromStatus(ProductStatus status) {
        return status == null ? null : status.name();
    }

    /** 字符串转换为商品状态枚举 */
    default ProductStatus toStatus(String code) {

        if (code == null) {
            return null;
        }

        try {
            return ProductStatus.valueOf(code);
        } catch (IllegalArgumentException e) {
            BizException error = new BizException(ErrorCode.INTERNAL_ERROR);
            error.initCause(e);
            throw error;
        }
    }

    /** 商品属性Map转换为JSON字符串 */
    default String writeAttributes(Map<String, String> attributes) {

        if (attributes == null) {
            return null;
        }

        try {
            return JSON.writeValueAsString(attributes);
        } catch (JsonProcessingException e) {
            BizException error = new BizException(ErrorCode.INTERNAL_ERROR);
            error.initCause(e);
            throw error;
        }
    }

    /** JSON字符串转换为商品属性Map */
    default Map<String, String> readAttributes(String text) {

        if (text == null) {
            return null;
        }

        try {
            return JSON.readValue(
                    text,
                    new TypeReference<Map<String, String>>() {}
            );
        } catch (JsonProcessingException e) {
            BizException error = new BizException(ErrorCode.INTERNAL_ERROR);
            error.initCause(e);
            throw error;
        }
    }
}