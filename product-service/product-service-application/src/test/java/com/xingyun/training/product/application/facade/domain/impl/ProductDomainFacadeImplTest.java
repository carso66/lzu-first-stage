package com.xingyun.training.product.application.facade.domain.impl;

import com.xingyun.training.product.common.enums.product.CommonStatusEnum;
import com.xingyun.training.product.common.enums.product.ProductStatusEnum;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.repository.ProductRepository;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import com.xingyun.training.product.domain.aggregate.product.valueobject.Price;
import com.xingyun.training.product.domain.aggregate.product.valueobject.Stock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * <p> @description 商品领域门面单元测试：校验商品/SKU 判空与库存扣减异常映射。
 *
 * @author : 李松岩
 * @date : 2026-12-17
 **/
@ExtendWith(MockitoExtension.class)
class ProductDomainFacadeImplTest {

    @Mock
    private ProductRepository productRepository;

    private ProductDomainFacadeImpl facade;

    @BeforeEach
    void setUp() {
        facade = new ProductDomainFacadeImpl(productRepository);
    }

    @Test
    void throwsProductNotFoundWhenMissing() {
        // Arrange
        when(productRepository.findById(404L)).thenReturn(Optional.empty());

        // Act
        BizException exception = assertThrows(BizException.class, () -> facade.getById(404L));

        // Assert
        assertEquals(ProductServiceErrorCode.PRODUCT_NOT_FOUND, exception.getErrorCode());
    }

    @Test
    void extractsTargetSkuFromAggregate() {
        // Arrange
        Sku target = buildSku(20L, 10L);
        Product product = buildProduct(10L, ProductStatusEnum.ON, List.of(buildSku(19L, 10L), target));
        when(productRepository.findBySkuId(20L)).thenReturn(Optional.of(product));

        // Act
        Sku actual = facade.getSku(20L);

        // Assert
        assertEquals(20L, actual.getId());
        assertEquals(9900L, actual.getPrice().getCents());
    }

    @Test
    void throwsSkuNotFoundWhenMissingOnGetOrDeduct() {
        // Arrange
        when(productRepository.findBySkuId(999L)).thenReturn(Optional.empty());

        // Act
        BizException getEx = assertThrows(BizException.class, () -> facade.getSku(999L));
        BizException deductEx = assertThrows(BizException.class, () -> facade.deductStock(999L, 1));

        // Assert
        assertEquals(ProductServiceErrorCode.SKU_NOT_FOUND, getEx.getErrorCode());
        assertEquals(ProductServiceErrorCode.SKU_NOT_FOUND, deductEx.getErrorCode());
        verify(productRepository, never()).deductStock(anyLong(), anyInt());
    }

    @Test
    void rejectsDeductWhenProductNotOnShelf() {
        // Arrange
        Product offProduct = buildProduct(10L, ProductStatusEnum.OFF, List.of(buildSku(20L, 10L)));
        when(productRepository.findBySkuId(20L)).thenReturn(Optional.of(offProduct));

        // Act
        BizException exception = assertThrows(BizException.class, () -> facade.deductStock(20L, 1));

        // Assert
        assertEquals(ProductServiceErrorCode.STOCK_NOT_ENOUGH, exception.getErrorCode());
        verify(productRepository, never()).deductStock(anyLong(), anyInt());
    }

    @Test
    void throwsStockNotEnoughWhenConditionalUpdateReturnsFalse() {
        // Arrange
        Product onProduct = buildProduct(10L, ProductStatusEnum.ON, List.of(buildSku(20L, 10L)));
        when(productRepository.findBySkuId(20L)).thenReturn(Optional.of(onProduct));
        when(productRepository.deductStock(20L, 1)).thenReturn(false);

        // Act
        BizException exception = assertThrows(BizException.class, () -> facade.deductStock(20L, 1));

        // Assert
        assertEquals(ProductServiceErrorCode.STOCK_NOT_ENOUGH, exception.getErrorCode());
        verify(productRepository).deductStock(20L, 1);
    }

    @Test
    void rejectsZeroOrNegativeDeductQuantityWithoutRepoAccess() {
        // Arrange
        int invalidQty = 0;

        // Act
        BizException exception = assertThrows(BizException.class, () -> facade.deductStock(20L, invalidQty));

        // Assert
        assertEquals(ProductServiceErrorCode.PARAM_ERROR, exception.getErrorCode());
        verifyNoInteractions(productRepository);
    }

    @Test
    void deductsStockSuccessfullyWhenOnShelfAndStockEnough() {
        // Arrange
        Product onProduct = buildProduct(10L, ProductStatusEnum.ON, List.of(buildSku(20L, 10L)));
        when(productRepository.findBySkuId(20L)).thenReturn(Optional.of(onProduct));
        when(productRepository.deductStock(20L, 1)).thenReturn(true);

        // Act
        facade.deductStock(20L, 1);

        // Assert
        verify(productRepository).deductStock(20L, 1);
    }

    private Product buildProduct(Long id, ProductStatusEnum status, List<Sku> skus) {
        Product product = new Product();
        product.setId(id);
        product.setName("T恤");
        product.setCategoryId(3L);
        product.setStatus(status);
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
