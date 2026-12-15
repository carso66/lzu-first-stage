package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.domain.aggregate.product.root.Product;
import com.xingyun.training.product.infrastructure.db.entity.ProductPO;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

import java.util.Map;

/**
 * <p> @description 商品 Domain <-> PO 转换器；SKU 在 sku 表，由 ProductRepository 装配，不在此转换。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface ProductPOConverter {

    /** 静态转换器实例。 */
    ProductPOConverter INSTANCE = Mappers.getMapper(ProductPOConverter.class);

    /** 转换为 PO。 */
    ProductPO toPO(Product product);

    /** 转换为领域对象（SKU 由仓储另行装配）。 */
    @Mapping(target = "skus", ignore = true)
    Product toDomain(ProductPO po);

    /** 属性字典转 JSON。 */
    default String fromAttributes(Map<String, String> attributes) {
        return JsonCodec.writeMap(attributes);
    }

    /** JSON 转属性字典。 */
    default Map<String, String> toAttributes(String json) {
        return JsonCodec.readMap(json);
    }
}
