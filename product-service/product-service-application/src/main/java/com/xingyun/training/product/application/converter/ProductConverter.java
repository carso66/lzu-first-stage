package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.client.domain.response.product.ProductResponse;
import com.xingyun.training.product.client.domain.response.product.SkuResponse;
import com.xingyun.training.product.common.domain.dto.product.SkuDTO;
import com.xingyun.training.product.common.enums.product.CommonStatusEnum;
import com.xingyun.training.product.common.enums.product.ProductStatusEnum;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import com.xingyun.training.product.domain.aggregate.product.valueobject.Price;
import com.xingyun.training.product.domain.aggregate.product.valueobject.Stock;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

/**
 * <p> @description 商品与 SKU 领域对象到契约响应转换器。
 *
 * @author : 李松岩
 * @date : 2026-12-17
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface ProductConverter {

    /** 静态转换器实例。 */
    ProductConverter INSTANCE = Mappers.getMapper(ProductConverter.class);

    /** 将商品聚合转换为响应对象。 */
    ProductResponse toResponse(Product product);

    /** 将 SKU 实体转换为商品明细规格 DTO。 */
    SkuDTO toSkuDto(Sku sku);

    /** 将 SKU 实体转换为交易侧规格响应。 */
    SkuResponse toSkuResponse(Sku sku);

    /** 映射商品状态枚举。 */
    default String mapProductStatus(ProductStatusEnum status) {
        return status == null ? null : status.name();
    }

    /** 映射单价值对象为分。 */
    default Long mapPrice(Price price) {
        return price == null ? null : price.getCents();
    }

    /** 映射库存值对象为件数。 */
    default Integer mapStock(Stock stock) {
        return stock == null ? null : stock.getQuantity();
    }

    /** 映射启停状态枚举为整数码。 */
    default Integer mapCommonStatus(CommonStatusEnum status) {
        return status == null ? null : status.getCode();
    }
}
