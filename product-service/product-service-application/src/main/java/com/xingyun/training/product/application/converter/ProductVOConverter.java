package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.application.domain.response.product.ProductVO;
import com.xingyun.training.product.application.domain.response.product.SkuVO;
import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.client.response.SkuResponse;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * 商品/SKU client Response -> HTTP ResponseVO 转换器（MapStruct 静态 INSTANCE）。
 */
@Mapper(builder = @Builder(disableBuilder = true))
public interface ProductVOConverter {

    ProductVOConverter INSTANCE = Mappers.getMapper(ProductVOConverter.class);

    ProductVO toVO(ProductResponse response);

    SkuVO toSkuVO(SkuResponse response);

    List<ProductVO> toVOList(List<ProductResponse> responses);
}
