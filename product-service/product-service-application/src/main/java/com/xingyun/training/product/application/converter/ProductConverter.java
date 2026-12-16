package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.client.response.SkuResponse;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * <p> @description 商品出参转换器：Domain -> Response；价格/库存从值对象拆回基本类型，
 * <p> 对外契约只暴露 Long / Integer，不暴露领域值对象。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface ProductConverter {

    /** 静态转换器实例。 */
    ProductConverter INSTANCE = Mappers.getMapper(ProductConverter.class);

    /**
     * 商品聚合转响应对象（含 SKU 列表）。
     */
    @Mapping(target = "skus", source = "skus")
    ProductResponse toResponse(Product product);

    /**
     * SKU 实体转响应对象：price.value / stock.value 拆出基本类型。
     */
    @Mapping(target = "price", source = "price.value")
    @Mapping(target = "stock", source = "stock.value")
    SkuResponse toSkuResponse(Sku sku);

    /**
     * SKU 列表转响应列表。
     */
    List<SkuResponse> toSkuResponseList(List<Sku> skus);
}
