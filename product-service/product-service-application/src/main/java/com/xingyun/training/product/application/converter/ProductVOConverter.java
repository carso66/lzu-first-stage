package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.application.domain.response.product.ProductResponseVO;
import com.xingyun.training.product.application.domain.response.product.SkuResponseVO;
import com.xingyun.training.product.client.domain.response.product.ProductResponse;
import com.xingyun.training.product.client.domain.response.product.SkuResponse;
import com.xingyun.training.product.common.domain.dto.PageResult;
import com.xingyun.training.product.common.domain.response.ApiResponse;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

/**
 * <p> @description 商品响应 VO 转换器。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface ProductVOConverter {

    /** 静态转换器实例。 */
    ProductVOConverter INSTANCE = Mappers.getMapper(ProductVOConverter.class);

    /** 发布商品。 */
    ApiResponse<ProductResponseVO> toResponse(ApiResponse<ProductResponse> response);

    /** 分页查询商品。 */
    ApiResponse<PageResult<ProductResponseVO>> toPageResponse(ApiResponse<PageResult<ProductResponse>> response);

    /** 查询交易规格。 */
    ApiResponse<SkuResponseVO> toSkuResponse(ApiResponse<SkuResponse> response);
}
