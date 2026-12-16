package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.application.domain.request.product.ProductCreateRequestVO;
import com.xingyun.training.product.application.domain.request.product.ProductIdRequestVO;
import com.xingyun.training.product.application.domain.request.product.ProductPageRequestVO;
import com.xingyun.training.product.application.domain.request.product.SkuDetailRequestVO;
import com.xingyun.training.product.application.domain.request.product.SkuRequestVO;
import com.xingyun.training.product.application.domain.request.product.StockDeductRequestVO;
import com.xingyun.training.product.client.request.ProductCreateRequest;
import com.xingyun.training.product.client.request.ProductIdRequest;
import com.xingyun.training.product.client.request.ProductPageRequest;
import com.xingyun.training.product.client.request.SkuDetailRequest;
import com.xingyun.training.product.client.request.SkuRequest;
import com.xingyun.training.product.client.request.StockDeductRequest;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

/**
 * <p> @description 商品 HTTP 入参转换器：RequestVO -> client Request（含 SKU 列表）。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface ProductRequestConverter {

    /** 静态转换器实例。 */
    ProductRequestConverter INSTANCE = Mappers.getMapper(ProductRequestConverter.class);

    /**
     * 发布商品 VO 转 client Request（SKU 列表逐项转换）。
     */
    ProductCreateRequest toRequest(ProductCreateRequestVO vo);

    /**
     * SKU VO 转 client Request。
     */
    SkuRequest toRequest(SkuRequestVO vo);

    /**
     * 商品 id VO 转 client Request。
     */
    ProductIdRequest toRequest(ProductIdRequestVO vo);

    /**
     * 分页 VO 转 client Request。
     */
    ProductPageRequest toRequest(ProductPageRequestVO vo);

    /**
     * 内部 SKU 查询 VO 转 client Request。
     */
    SkuDetailRequest toRequest(SkuDetailRequestVO vo);

    /**
     * 内部扣库存 VO 转 client Request。
     */
    StockDeductRequest toRequest(StockDeductRequestVO vo);
}
