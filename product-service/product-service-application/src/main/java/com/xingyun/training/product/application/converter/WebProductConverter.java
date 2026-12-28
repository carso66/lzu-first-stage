package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.application.vo.ProductRequests;
import com.xingyun.training.product.application.vo.ProductViews;
import com.xingyun.training.product.client.request.AttributeTemplateCreateRequest;
import com.xingyun.training.product.client.request.CategoryCreateRequest;
import com.xingyun.training.product.client.request.CategoryUpdateRequest;
import com.xingyun.training.product.client.request.ProductCreateRequest;
import com.xingyun.training.product.client.request.SkuRequest;
import com.xingyun.training.product.client.request.StockDeductRequest;
import com.xingyun.training.product.client.response.AttributeTemplateResponse;
import com.xingyun.training.product.client.response.CategoryResponse;
import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.client.response.SkuResponse;
import com.xingyun.training.product.common.api.PageResult;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/** 在 HTTP VO 和商品服务 Request/Response 之间转换。 */
@Mapper
public interface WebProductConverter {
    WebProductConverter INSTANCE = Mappers.getMapper(WebProductConverter.class);

    CategoryCreateRequest toRequest(ProductRequests.CreateCategory request);

    CategoryUpdateRequest toRequest(ProductRequests.UpdateCategory request);

    AttributeTemplateCreateRequest toRequest(ProductRequests.CreateTemplate request);

    ProductCreateRequest toRequest(ProductRequests.CreateProduct request);

    SkuRequest toRequest(ProductRequests.Sku request);

    StockDeductRequest toRequest(ProductRequests.DeductStock request);

    ProductViews.Category toView(CategoryResponse response);

    ProductViews.Template toView(AttributeTemplateResponse response);

    ProductViews.Product toView(ProductResponse response);

    ProductViews.Sku toView(SkuResponse response);

    List<ProductViews.Category> toCategories(List<CategoryResponse> responses);

    List<ProductViews.Template> toTemplates(List<AttributeTemplateResponse> responses);

    PageResult<ProductViews.Product> toPage(PageResult<ProductResponse> response);
}
