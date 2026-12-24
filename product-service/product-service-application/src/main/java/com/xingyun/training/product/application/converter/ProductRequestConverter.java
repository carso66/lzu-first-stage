package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.application.domain.request.product.ProductCreateRequestVO;
import com.xingyun.training.product.application.domain.request.product.StockDeductRequestVO;
import com.xingyun.training.product.application.domain.request.product.StockRestoreRequestVO;
import com.xingyun.training.product.client.domain.request.product.ProductCreateRequest;
import com.xingyun.training.product.client.domain.request.product.StockDeductRequest;
import com.xingyun.training.product.client.domain.request.product.StockRestoreRequest;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

/**
 * <p> @description 商品请求转换器。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface ProductRequestConverter {

    /** 静态转换器实例。 */
    ProductRequestConverter INSTANCE = Mappers.getMapper(ProductRequestConverter.class);

    /** 发布商品。 */
    ProductCreateRequest toRequest(ProductCreateRequestVO vo);

    /** 扣减规格库存。 */
    StockDeductRequest toRequest(StockDeductRequestVO vo);

    /** 转换交易库存回补请求。 */
    StockRestoreRequest toRequest(StockRestoreRequestVO vo);
}
