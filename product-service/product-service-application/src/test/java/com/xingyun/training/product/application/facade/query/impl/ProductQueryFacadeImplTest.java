package com.xingyun.training.product.application.facade.query.impl;

import com.xingyun.training.product.application.facade.domain.ProductDomainFacade;
import com.xingyun.training.product.client.domain.response.product.ProductResponse;
import com.xingyun.training.product.client.domain.response.product.SkuResponse;
import com.xingyun.training.product.common.domain.dto.PageResult;
import com.xingyun.training.product.common.enums.product.CommonStatusEnum;
import com.xingyun.training.product.common.enums.product.ProductStatusEnum;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import com.xingyun.training.product.domain.aggregate.product.valueobject.Price;
import com.xingyun.training.product.domain.aggregate.product.valueobject.Stock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * <p> @description 商品读操作门面单元测试：校验详情、分页状态枚举校验及 SKU 查询。
 *
 * @author : 李松岩
 * @date : 2026-12-17
 **/
@ExtendWith(MockitoExtension.class)
class ProductQueryFacadeImplTest {

    @Mock
    private ProductDomainFacade productDomainFacade;

    private ProductQueryFacadeImpl queryFacade;

    @BeforeEach
    void setUp() {
        queryFacade = new ProductQueryFacadeImpl(productDomainFacade);
    }

    @Test
    void returnsDetailAndSkuResponses() {
        // Arrange
        Sku sku = buildSku(11L, 10L);
        Product product = buildProduct(10L, ProductStatusEnum.ON, List.of(sku));
        when(productDomainFacade.getById(10L)).thenReturn(product);
        when(productDomainFacade.getSku(11L)).thenReturn(sku);

        // Act
        ProductResponse detail = queryFacade.detail(10L);
        SkuResponse skuResponse = queryFacade.getSku(11L);

        // Assert
        assertEquals(10L, detail.getId());
        assertEquals("ON", detail.getStatus());
        assertEquals(9900L, detail.getSkus().get(0).getPrice());
        assertEquals(11L, skuResponse.getId());
        assertEquals(1, skuResponse.getStatus());
    }

    @Test
    void queriesPageWithValidStatusAndRejectsInvalidStatusOrPaging() {
        // Arrange
        Product product = buildProduct(10L, ProductStatusEnum.ON, List.of(buildSku(11L, 10L)));
        when(productDomainFacade.page(1, 10, "T恤", ProductStatusEnum.ON, 3L))
                .thenReturn(PageResult.of(List.of(product), 1L, 1, 10));

        // Act
        PageResult<ProductResponse> validPage = queryFacade.page(1, 10, "T恤", "ON", 3L);
        BizException badStatus = assertThrows(BizException.class,
                () -> queryFacade.page(1, 10, null, "UNKNOWN", null));
        BizException badPage = assertThrows(BizException.class,
                () -> queryFacade.page(0, 10, null, null, null));

        // Assert
        assertEquals(1L, validPage.getTotal());
        assertEquals("ON", validPage.getList().get(0).getStatus());
        assertEquals(ProductServiceErrorCode.PARAM_ERROR, badStatus.getErrorCode());
        assertEquals(ProductServiceErrorCode.PARAM_ERROR, badPage.getErrorCode());
        verify(productDomainFacade).page(1, 10, "T恤", ProductStatusEnum.ON, 3L);
    }

    @Test
    void rejectsInvalidStatusWithoutCallingDomainFacade() {
        // Arrange
        String invalidStatus = "invalid";

        // Act
        BizException ex = assertThrows(BizException.class,
                () -> queryFacade.page(1, 10, null, invalidStatus, null));

        // Assert
        assertEquals(ProductServiceErrorCode.PARAM_ERROR, ex.getErrorCode());
        verifyNoInteractions(productDomainFacade);
    }

    private Product buildProduct(Long id, ProductStatusEnum status, List<Sku> skus) {
        Product product = new Product();
        product.setId(id);
        product.setName("纯棉短袖 T 恤");
        product.setCategoryId(3L);
        product.setStatus(status);
        product.setAttributes(Map.of("颜色", "白色"));
        product.setSkus(skus);
        return product;
    }

    private Sku buildSku(Long id, Long productId) {
        Sku sku = new Sku();
        sku.setId(id);
        sku.setProductId(productId);
        sku.setSpec("白色 M 码");
        sku.setPrice(Price.of(9900L));
        sku.setStock(Stock.of(1));
        sku.setStatus(CommonStatusEnum.ENABLED);
        return sku;
    }
}
