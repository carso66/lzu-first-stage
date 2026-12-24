package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.application.domain.request.AttributeTemplateCreateRequestVO;
import com.xingyun.training.product.application.domain.request.CategoryCreateRequestVO;
import com.xingyun.training.product.application.domain.request.CategoryUpdateRequestVO;
import com.xingyun.training.product.application.domain.request.ProductCreateRequestVO;
import com.xingyun.training.product.application.domain.request.SkuRequestVO;
import com.xingyun.training.product.application.domain.request.StockDeductRequestVO;
import com.xingyun.training.product.client.request.AttributeTemplateCreateRequest;
import com.xingyun.training.product.client.request.CategoryCreateRequest;
import com.xingyun.training.product.client.request.CategoryUpdateRequest;
import com.xingyun.training.product.client.request.ProductCreateRequest;
import com.xingyun.training.product.client.request.SkuRequest;
import com.xingyun.training.product.client.request.StockDeductRequest;
import com.xingyun.training.product.client.request.StockRestoreRequest;
import com.xingyun.training.product.application.domain.request.StockRestoreRequestVO;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

@Mapper
public interface ProductRequestConverter {
    ProductRequestConverter INSTANCE = Mappers.getMapper(ProductRequestConverter.class);

    CategoryCreateRequest toRequest(CategoryCreateRequestVO vo);

    CategoryUpdateRequest toRequest(CategoryUpdateRequestVO vo);

    AttributeTemplateCreateRequest toRequest(AttributeTemplateCreateRequestVO vo);

    ProductCreateRequest toRequest(ProductCreateRequestVO vo);

    SkuRequest toRequest(SkuRequestVO vo);

    StockDeductRequest toRequest(StockDeductRequestVO vo);

    StockRestoreRequest toRequest(StockRestoreRequestVO vo);
}
