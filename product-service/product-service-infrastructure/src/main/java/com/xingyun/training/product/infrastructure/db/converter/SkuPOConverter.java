package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.infrastructure.db.entity.SkuPO;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

/**
 * <p> @description SKU Domain <-> PO 转换器（MapStruct）：字段同名同型，直接映射。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface SkuPOConverter {

    SkuPOConverter INSTANCE = Mappers.getMapper(SkuPOConverter.class);

    SkuPO toPO(Sku sku);

    @Mapping(target = "productName", ignore = true)
    Sku toDomain(SkuPO po);
}
