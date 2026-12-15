package com.xingyun.training.product.application.facade.domain.impl;

import com.xingyun.training.product.common.domain.dto.PageResult;
import com.xingyun.training.product.common.enums.category.CommonStatusEnum;
import com.xingyun.training.product.common.enums.product.ProductStatusEnum;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.repository.ProductRepository;
import com.xingyun.training.product.domain.aggregate.product.repository.SkuRepository;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import com.xingyun.training.product.domain.aggregate.product.valueobject.Price;
import com.xingyun.training.product.domain.aggregate.product.valueobject.Stock;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * <p> @description 单元测试：ProductDomainFacadeImplTest，覆盖状态归一、分页参数、条件更新扣库存的三条分支。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class ProductDomainFacadeImplTest {

    private static final long PRODUCT_ID = 5L;
    private static final long SKU_ID = 50L;
    private static final long PRICE = 9900L;
    private static final int STOCK = 10;

    private final ProductRepository productRepository = mock(ProductRepository.class);
    private final SkuRepository skuRepository = mock(SkuRepository.class);
    private final ProductDomainFacadeImpl facade =
            new ProductDomainFacadeImpl(productRepository, skuRepository);

    private static Sku sku() {
        Sku sku = new Sku();
        sku.setPrice(new Price(PRICE));
        sku.setStock(new Stock(STOCK));
        return sku;
    }

    private static Product product(Sku... skus) {
        Product product = new Product();
        product.setName("连衣裙");
        product.setCategoryId(1L);
        product.setSkus(List.of(skus));
        return product;
    }

    @Test
    void createShouldDefaultDraftStatusAndEnabledSku() {
        // Arrange
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        Product result = facade.create(product(sku()));

        // Assert
        assertEquals(ProductStatusEnum.DRAFT.getCode(), result.getStatus());
        assertEquals(CommonStatusEnum.ENABLED.getCode(), result.getSkus().get(0).getStatus());
        verify(productRepository).save(any(Product.class));
    }

    @Test
    void createShouldRejectInvalidStatus() {
        // Arrange
        Product product = product(sku());
        product.setStatus("UNKNOWN");

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.create(product));

        // Assert
        assertEquals(ProductServiceErrorCode.PRODUCT_STATUS_INVALID.getCode(), ex.getCode());
        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void createShouldRejectSkuWithoutPrice() {
        // Arrange
        Sku sku = new Sku();
        sku.setStock(new Stock(STOCK));

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.create(product(sku)));

        // Assert
        assertEquals(ProductServiceErrorCode.PRICE_INVALID.getCode(), ex.getCode());
        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void getByIdShouldThrowWhenProductMissing() {
        // Arrange
        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.empty());

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.getById(PRODUCT_ID));

        // Assert
        assertEquals(ProductServiceErrorCode.PRODUCT_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    void pageShouldNormalizeStatusAndDelegate() {
        // Arrange
        PageResult<Product> expected = PageResult.of(List.of(), 0L, 1, 10);
        when(productRepository.page(1, 10, "连衣裙", "ON", null)).thenReturn(expected);

        // Act
        PageResult<Product> result = facade.page(1, 10, "连衣裙", "on", null);

        // Assert
        assertSame(expected, result);
        verify(productRepository).page(1, 10, "连衣裙", "ON", null);
    }

    @Test
    void pageShouldRejectIllegalStatus() {
        // Act
        BizException ex = assertThrows(BizException.class,
                () -> facade.page(1, 10, null, "UNKNOWN", null));

        // Assert
        assertEquals(ProductServiceErrorCode.PRODUCT_STATUS_INVALID.getCode(), ex.getCode());
        verifyNoInteractions(productRepository);
    }

    @Test
    void pageShouldRejectInvalidPaging() {
        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.page(0, 10, null, null, null));

        // Assert
        assertEquals(ProductServiceErrorCode.PARAM_ERROR.getCode(), ex.getCode());
        verifyNoInteractions(productRepository);
    }

    @Test
    void updateStatusShouldThrowWhenProductMissing() {
        // Arrange
        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.empty());

        // Act
        BizException ex = assertThrows(BizException.class,
                () -> facade.updateStatus(PRODUCT_ID, ProductStatusEnum.ON.getCode()));

        // Assert
        assertEquals(ProductServiceErrorCode.PRODUCT_NOT_FOUND.getCode(), ex.getCode());
        verify(productRepository, never()).updateStatus(anyLong(), anyString());
    }

    @Test
    void updateStatusShouldRejectBlankStatus() {
        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.updateStatus(PRODUCT_ID, " "));

        // Assert
        assertEquals(ProductServiceErrorCode.PRODUCT_STATUS_INVALID.getCode(), ex.getCode());
        verifyNoInteractions(productRepository);
    }

    @Test
    void updateStatusShouldDelegateWhenProductExists() {
        // Arrange
        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product()));

        // Act
        facade.updateStatus(PRODUCT_ID, ProductStatusEnum.ON.getCode());

        // Assert
        verify(productRepository).updateStatus(PRODUCT_ID, ProductStatusEnum.ON.getCode());
    }

    @Test
    void getSkuShouldThrowWhenSkuMissing() {
        // Arrange
        when(skuRepository.findById(SKU_ID)).thenReturn(Optional.empty());

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.getSku(SKU_ID));

        // Assert
        assertEquals(ProductServiceErrorCode.SKU_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    void getSkuShouldReturnSku() {
        // Arrange
        Sku sku = sku();
        when(skuRepository.findById(SKU_ID)).thenReturn(Optional.of(sku));

        // Act / Assert
        assertSame(sku, facade.getSku(SKU_ID));
    }

    @Test
    void deductStockShouldDelegateWhenSucceeded() {
        // Arrange
        when(skuRepository.deductStock(SKU_ID, 3)).thenReturn(true);

        // Act
        facade.deductStock(SKU_ID, 3);

        // Assert
        verify(skuRepository).deductStock(SKU_ID, 3);
        verify(skuRepository, never()).findById(anyLong());
    }

    @Test
    void deductStockShouldRejectNonPositiveQuantity() {
        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.deductStock(SKU_ID, 0));

        // Assert
        assertEquals(ProductServiceErrorCode.STOCK_INVALID.getCode(), ex.getCode());
        verify(skuRepository, never()).deductStock(anyLong(), anyInt());
    }

    @Test
    void deductStockShouldThrowStockNotEnoughWhenSkuExists() {
        // Arrange
        when(skuRepository.deductStock(SKU_ID, STOCK + 1)).thenReturn(false);
        when(skuRepository.findById(SKU_ID)).thenReturn(Optional.of(sku()));

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.deductStock(SKU_ID, STOCK + 1));

        // Assert
        assertEquals(ProductServiceErrorCode.STOCK_NOT_ENOUGH.getCode(), ex.getCode());
    }

    @Test
    void deductStockShouldThrowSkuNotFoundWhenSkuMissing() {
        // Arrange
        when(skuRepository.deductStock(SKU_ID, STOCK + 1)).thenReturn(false);
        when(skuRepository.findById(SKU_ID)).thenReturn(Optional.empty());

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.deductStock(SKU_ID, STOCK + 1));

        // Assert
        assertEquals(ProductServiceErrorCode.SKU_NOT_FOUND.getCode(), ex.getCode());
    }
}
