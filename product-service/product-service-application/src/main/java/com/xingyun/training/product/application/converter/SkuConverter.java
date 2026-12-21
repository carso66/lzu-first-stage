package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.client.response.SkuResponse;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

/**
 * SKU 聚合实体 → SKU 响应 DTO 转换器。
 */
@Mapper(builder = @Builder(disableBuilder = true))
public interface SkuConverter {

    SkuConverter INSTANCE = Mappers.getMapper(SkuConverter.class);

    /**
     * Sku → SkuResponse（字段同名同型，MapStruct 全自动映射）。
     */
    SkuResponse toResponse(Sku sku);
}
