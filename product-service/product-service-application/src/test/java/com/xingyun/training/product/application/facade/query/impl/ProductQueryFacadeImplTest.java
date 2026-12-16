package com.xingyun.training.product.application.facade.query.impl;

import com.xingyun.training.product.application.facade.domain.ProductDomainFacade;
import com.xingyun.training.product.client.request.ProductIdRequest;
import com.xingyun.training.product.client.request.ProductPageRequest;
import com.xingyun.training.product.client.request.SkuDetailRequest;
import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.client.response.SkuResponse;
import com.xingyun.training.product.common.domain.dto.PageResult;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import com.xingyun.training.product.domain.aggregate.product.valueobject.Price;
import com.xingyun.training.product.domain.aggregate.product.valueobject.Stock;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * <p> @description 单元测试：ProductQueryFacadeImplTest，覆盖分页参数归一、状态透传与值对象拆包。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class ProductQueryFacadeImplTest {

    private static final long PRODUCT_ID = 5L;
    private static final long SKU_ID = 50L;
    private static final long CATEGORY_ID = 2L;
    private static final long PRICE = 9900L;

    private final ProductDomainFacade productDomainFacade = mock(ProductDomainFacade.class);
    private final ProductQueryFacadeImpl facade = new ProductQueryFacadeImpl(productDomainFacade);

    private static Sku sku(int stock) {
        Sku sku = new Sku();
        sku.setId(SKU_ID);
        sku.setProductId(PRODUCT_ID);
        sku.setSpec("颜色:白");
        sku.setPrice(new Price(PRICE));
        sku.setStock(new Stock(stock));
        sku.setStatus(1);
        return sku;
    }

    private static Product product() {
        Product product = new Product();
        product.setId(PRODUCT_ID);
        product.setName("连衣裙");
        product.setCategoryId(CATEGORY_ID);
        product.setStatus("DRAFT");
        product.setSkus(List.of(sku(7)));
        return product;
    }

    @Test
    void detailShouldMapAggregateWithSkus() {
        // Arrange
        when(productDomainFacade.getById(PRODUCT_ID)).thenReturn(product());
        ProductIdRequest request = new ProductIdRequest();
        request.setId(PRODUCT_ID);

        // Act
        ProductResponse response = facade.detail(request);

        // Assert
        assertEquals(PRODUCT_ID, response.getId());
        assertEquals(1, response.getSkus().size());
        assertEquals(PRICE, response.getSkus().get(0).getPrice());
        verify(productDomainFacade).getById(PRODUCT_ID);
    }

    @Test
    void pageShouldNormalizePagingAndMapList() {
        // Arrange：page=0、size=500、keyword 带空格 → 归一为 1 / 100 / "裙"
        PageResult<Product> domainPage = PageResult.of(List.of(product()), 1L, 1, 100);
        when(productDomainFacade.page(1, 100, "裙", null, CATEGORY_ID)).thenReturn(domainPage);
        ProductPageRequest request = new ProductPageRequest();
        request.setPage(0);
        request.setSize(500);
        request.setKeyword("  裙  ");
        request.setCategoryId(CATEGORY_ID);

        // Act
        PageResult<ProductResponse> result = facade.page(request);

        // Assert
        assertEquals(1L, result.getTotal());
        assertEquals(1, result.getList().size());
        assertEquals(100, result.getSize());
        assertEquals(PRICE, result.getList().get(0).getSkus().get(0).getPrice());
        verify(productDomainFacade).page(1, 100, "裙", null, CATEGORY_ID);
    }

    @Test
    void pageShouldPassStatusThrough() {
        // Arrange：状态合法性由领域门面按 4102 校验，这里只验证透传
        ProductPageRequest request = new ProductPageRequest();
        request.setPage(1);
        request.setSize(10);
        request.setStatus("ON");
        when(productDomainFacade.page(1, 10, null, "ON", null))
                .thenReturn(PageResult.of(List.of(), 0L, 1, 10));

        // Act
        PageResult<ProductResponse> result = facade.page(request);

        // Assert
        assertEquals(0L, result.getTotal());
        verify(productDomainFacade).page(1, 10, null, "ON", null);
    }

    @Test
    void skuDetailShouldFlattenValueObjects() {
        // Arrange
        when(productDomainFacade.getSku(SKU_ID)).thenReturn(sku(7));
        SkuDetailRequest request = new SkuDetailRequest();
        request.setSkuId(SKU_ID);

        // Act
        SkuResponse response = facade.skuDetail(request);

        // Assert
        assertEquals(PRICE, response.getPrice());
        assertEquals(7, response.getStock());
        assertEquals(PRODUCT_ID, response.getProductId());
        assertEquals(SKU_ID, response.getId());
    }
}
