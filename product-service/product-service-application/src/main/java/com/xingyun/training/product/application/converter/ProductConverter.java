package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.client.request.ProductCreateRequest;
import com.xingyun.training.product.client.request.SkuRequest;
import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.client.response.SkuResponse;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import com.xingyun.training.product.domain.aggregate.product.valueobject.Price;
import com.xingyun.training.product.domain.aggregate.product.valueobject.Stock;
import org.mapstruct.AfterMapping;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * <p> @description 商品对象转换器：Request -> Domain（金额/库存包成值对象）、Domain -> Response（拆回基本类型）；
 * <p> 非法价格/库存由 Price.of / Stock.of 抛 4402 / 4403，业务代码不手写校验文案。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface ProductConverter {

    /** 静态转换器实例。 */
    ProductConverter INSTANCE = Mappers.getMapper(ProductConverter.class);

    /**
     * 发布请求转商品聚合：状态由领域门面置为 DRAFT。
     */
    @Mapping(target = "status", ignore = true)
    Product toDomain(ProductCreateRequest request);

    /**
     * SKU 入参转实体：price / stock 由 AfterMapping 包装成值对象。
     */
    @Mapping(target = "price", ignore = true)
    @Mapping(target = "stock", ignore = true)
    @Mapping(target = "productId", ignore = true)
    @Mapping(target = "status", ignore = true)
    Sku toDomain(SkuRequest request);

    /**
     * 把 Long / Integer 入参包装成值对象：价格非正抛 4402，库存为负抛 4403。
     */
    @AfterMapping
    default void fillSkuValueObjects(SkuRequest request, @MappingTarget Sku sku) {
        sku.setPrice(Price.of(request.getPrice()));
        sku.setStock(Stock.of(request.getStock()));
    }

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
