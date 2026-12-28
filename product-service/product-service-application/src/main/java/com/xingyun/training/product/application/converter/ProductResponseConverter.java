package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.client.response.AttributeTemplateResponse;
import com.xingyun.training.product.client.response.CategoryResponse;
import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.client.response.SkuResponse;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.domain.model.attribute.AttributeTemplate;
import com.xingyun.training.product.domain.model.category.Category;
import com.xingyun.training.product.domain.model.product.Product;
import com.xingyun.training.product.domain.model.product.Sku;
import com.xingyun.training.product.domain.model.product.valueobject.Price;
import com.xingyun.training.product.domain.model.product.valueobject.Stock;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

/** 把业务对象转成服务接口返回的数据。 */
@Mapper(builder = @Builder(disableBuilder = true))
public interface ProductResponseConverter {
    ProductResponseConverter INSTANCE = Mappers.getMapper(ProductResponseConverter.class);

    /** 树节点的 children 由类目查询一次性组装。 */
    @Mapping(target = "children", ignore = true)
    CategoryResponse toResponse(Category category);

    AttributeTemplateResponse toResponse(AttributeTemplate template);

    ProductResponse toResponse(Product product);

    SkuResponse toResponse(Sku sku);

    default Integer statusCode(CommonStatus status) { return status == null ? null : status.getCode(); }

    default Long cents(Price price) { return price == null ? null : price.cents(); }

    default Integer quantity(Stock stock) { return stock == null ? null : stock.quantity(); }
}
