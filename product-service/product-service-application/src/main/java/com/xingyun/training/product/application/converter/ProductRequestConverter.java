package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.application.domain.request.product.ProductCreateRequestVO;
import com.xingyun.training.product.application.domain.request.product.SkuRequestVO;
import com.xingyun.training.product.application.domain.request.sku.StockDeductRequestVO;
import com.xingyun.training.product.client.request.ProductCreateRequest;
import com.xingyun.training.product.client.request.SkuRequest;
import com.xingyun.training.product.client.request.StockDeductRequest;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

/**
 * 商品/SKU HTTP RequestVO -> client Request 转换器（MapStruct 静态 INSTANCE）。
 */
@Mapper(builder = @Builder(disableBuilder = true))
public interface ProductRequestConverter {

    ProductRequestConverter INSTANCE = Mappers.getMapper(ProductRequestConverter.class);

    ProductCreateRequest toRequest(ProductCreateRequestVO vo);

    SkuRequest toSkuRequest(SkuRequestVO vo);

    StockDeductRequest toRequest(StockDeductRequestVO vo);
}
