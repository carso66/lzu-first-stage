package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.common.enums.product.ProductStatusEnum;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import com.xingyun.training.product.infrastructure.db.entity.ProductPO;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

import java.util.Map;

/**
 * <p> @description 商品 Domain 与 PO 转换器（MapStruct 静态实例）。
 *
 * @author : 李松岩
 * @date : 2026-12-17
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface ProductPOConverter {

    /** 静态转换器实例，直接通过 INSTANCE 使用，不交给 Spring 注入。 */
    ProductPOConverter INSTANCE = Mappers.getMapper(ProductPOConverter.class);

    /** 领域对象转换为持久化对象。 */
    ProductPO toPO(Product product);

    /** 持久化对象转换为领域对象（SKU 列表由仓储批量查询并回填）。 */
    @Mapping(target = "skus", ignore = true)
    Product toDomain(ProductPO po);

    /** 将商品状态枚举转换为数据库状态字符串。 */
    default String fromStatus(ProductStatusEnum status) {
        return status == null ? null : status.name();
    }

    /** 将数据库状态字符串转换为商品状态枚举。 */
    default ProductStatusEnum toStatus(String status) {
        return status == null ? null : ProductStatusEnum.from(status);
    }

    /** 将属性映射转换为 JSON 对象字符串。 */
    default String fromAttributes(Map<String, String> attributes) {
        return PoJsonConverter.toJson(attributes);
    }

    /** 将 JSON 对象字符串转换为属性映射。 */
    default Map<String, String> toAttributes(String attributesJson) {
        return PoJsonConverter.toStringMap(attributesJson);
    }
}
