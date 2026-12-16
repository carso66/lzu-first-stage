package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.application.domain.response.product.ProductResponseVO;
import com.xingyun.training.product.application.domain.response.product.SkuResponseVO;
import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.client.response.SkuResponse;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

/**
 * <p> @description 商品 HTTP 出参转换器：Response -> ResponseVO（SKU 列表逐项转换）。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface ProductVOConverter {

    /** 静态转换器实例。 */
    ProductVOConverter INSTANCE = Mappers.getMapper(ProductVOConverter.class);

    /**
     * 商品响应转 VO（含 SKU 列表）。
     */
    ProductResponseVO toVO(ProductResponse response);

    /**
     * SKU 响应转 VO。
     */
    SkuResponseVO toVO(SkuResponse response);
}
