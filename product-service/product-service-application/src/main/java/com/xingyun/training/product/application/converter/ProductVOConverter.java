package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.application.domain.response.AttributeTemplateResponseVO;
import com.xingyun.training.product.application.domain.response.CategoryResponseVO;
import com.xingyun.training.product.application.domain.response.ProductResponseVO;
import com.xingyun.training.product.application.domain.response.SkuResponseVO;
import com.xingyun.training.product.client.response.AttributeTemplateResponse;
import com.xingyun.training.product.client.response.CategoryResponse;
import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.client.response.SkuResponse;
import com.xingyun.training.product.common.api.PageResult;
import com.xingyun.training.product.common.domain.dto.sku.SkuDTO;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

@Mapper
public interface ProductVOConverter {
    ProductVOConverter INSTANCE = Mappers.getMapper(ProductVOConverter.class);

    CategoryResponseVO toVO(CategoryResponse response);

    List<CategoryResponseVO> toTree(List<CategoryResponse> categories);

    AttributeTemplateResponseVO toVO(AttributeTemplateResponse response);

    List<AttributeTemplateResponseVO> toTemplates(List<AttributeTemplateResponse> templates);

    ProductResponseVO toVO(ProductResponse response);

    PageResult<ProductResponseVO> toPage(PageResult<ProductResponse> page);

    SkuResponseVO toVO(SkuResponse response);

    SkuResponseVO toVO(SkuDTO sku);
}
