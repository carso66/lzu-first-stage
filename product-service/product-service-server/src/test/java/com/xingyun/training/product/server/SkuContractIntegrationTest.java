package com.xingyun.training.product.server;

import com.xingyun.training.product.client.facade.ProductFacade;
import com.xingyun.training.product.client.request.StockDeductRequest;
import com.xingyun.training.product.client.response.SkuResponse;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.repository.SkuRepository;
import com.xingyun.training.product.infrastructure.db.entity.ProductPO;
import com.xingyun.training.product.infrastructure.db.entity.SkuPO;
import com.xingyun.training.product.infrastructure.db.mapper.ProductMapper;
import com.xingyun.training.product.infrastructure.db.mapper.SkuMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * <p> @description 内部 SKU 契约与扣减状态矩阵集成测试（真实 H2 + 条件 UPDATE）。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@SpringBootTest
class SkuContractIntegrationTest {

    @Autowired
    private ProductFacade productFacade;

    @Autowired
    private ProductMapper productMapper;

    @Autowired
    private SkuMapper skuMapper;

    @Autowired
    private SkuRepository skuRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void cleanTables() {
        jdbcTemplate.update("DELETE FROM sku");
        jdbcTemplate.update("DELETE FROM product");
        jdbcTemplate.update("DELETE FROM attribute_template");
        jdbcTemplate.update("DELETE FROM category");
    }

    @Test
    void skuQueryReturnsRealtimeStateAndDerivedAvailability() {
        Long draftSku = seed(ProductStatus.DRAFT, 1, 5);
        Long offSku = seed(ProductStatus.OFF, 1, 5);
        Long disabledSku = seed(ProductStatus.ON, 0, 5);
        Long zeroSku = seed(ProductStatus.ON, 1, 0);
        Long onSku = seed(ProductStatus.ON, 1, 5);

        assertSku(draftSku, "DRAFT", 1, 5, false);
        assertSku(offSku, "OFF", 1, 5, false);
        assertSku(disabledSku, "ON", 0, 5, false);
        assertSku(zeroSku, "ON", 1, 0, false);
        assertSku(onSku, "ON", 1, 5, true);
    }

    @Test
    void conditionalSqlItselfRejectsNonOnDisabledAndZeroStock() {
        Long draftSku = seed(ProductStatus.DRAFT, 1, 5);
        Long offSku = seed(ProductStatus.OFF, 1, 5);
        Long disabledSku = seed(ProductStatus.ON, 0, 5);
        Long zeroSku = seed(ProductStatus.ON, 1, 0);
        Long onSku = seed(ProductStatus.ON, 1, 1);

        assertFalse(skuRepository.deductStock(draftSku, 1));
        assertFalse(skuRepository.deductStock(offSku, 1));
        assertFalse(skuRepository.deductStock(disabledSku, 1));
        assertFalse(skuRepository.deductStock(zeroSku, 1));
        assertEquals(5, stock(draftSku));
        assertEquals(5, stock(offSku));

        assertTrue(skuRepository.deductStock(onSku, 1));
        assertEquals(0, stock(onSku));
    }

    @Test
    void facadeDeductReturnsExactCodesAndNeverPartiallyDeducts() {
        Long draftSku = seed(ProductStatus.DRAFT, 1, 5);
        Long offSku = seed(ProductStatus.OFF, 1, 5);
        Long disabledSku = seed(ProductStatus.ON, 0, 5);
        Long zeroSku = seed(ProductStatus.ON, 1, 0);
        Long onSku = seed(ProductStatus.ON, 1, 2);

        assertDeductRejected(draftSku, 1, ProductServiceErrorCode.STOCK_NOT_ENOUGH);
        assertDeductRejected(offSku, 1, ProductServiceErrorCode.STOCK_NOT_ENOUGH);
        assertDeductRejected(disabledSku, 1, ProductServiceErrorCode.STOCK_NOT_ENOUGH);
        assertDeductRejected(zeroSku, 1, ProductServiceErrorCode.STOCK_NOT_ENOUGH);
        assertDeductRejected(onSku, 3, ProductServiceErrorCode.STOCK_NOT_ENOUGH);
        assertDeductRejected(onSku, 0, ProductServiceErrorCode.PARAM_ERROR);
        assertEquals(2, stock(onSku));

        assertTrue(productFacade.deductStock(onSku, deductRequest(2)).getData());
        assertEquals(0, stock(onSku));
        assertDeductRejected(onSku, 1, ProductServiceErrorCode.STOCK_NOT_ENOUGH);
        assertSku(onSku, "ON", 1, 0, false);

        assertDeductRejected(99999L, 1, ProductServiceErrorCode.SKU_NOT_FOUND);
        assertEquals(ProductServiceErrorCode.SKU_NOT_FOUND.getCode(),
                assertThrows(BizException.class, () -> productFacade.getSku(99999L)).getCode());
    }

    private void assertSku(Long skuId, String productStatus, int status, int stock, boolean available) {
        SkuResponse sku = productFacade.getSku(skuId).getData();
        assertEquals(productStatus, sku.getProductStatus());
        assertEquals(status, sku.getStatus());
        assertEquals(stock, sku.getStock());
        assertEquals(available, sku.getAvailable());
    }

    private void assertDeductRejected(Long skuId, int quantity, ProductServiceErrorCode expected) {
        BizException exception = assertThrows(BizException.class,
                () -> productFacade.deductStock(skuId, deductRequest(quantity)));
        assertEquals(expected.getCode(), exception.getCode());
    }

    private StockDeductRequest deductRequest(int quantity) {
        StockDeductRequest request = new StockDeductRequest();
        request.setQuantity(quantity);
        return request;
    }

    private int stock(Long skuId) {
        return skuRepository.findById(skuId).orElseThrow().getStock().getQuantity();
    }

    private Long seed(ProductStatus productStatus, int skuStatus, int stock) {
        ProductPO product = new ProductPO();
        product.setName("契约测试商品");
        product.setCategoryId(1L);
        product.setStatus(productStatus.name());
        productMapper.insert(product);

        SkuPO sku = new SkuPO();
        sku.setProductId(product.getId());
        sku.setSpec("规格");
        sku.setPrice(9900L);
        sku.setStock(stock);
        sku.setStatus(skuStatus);
        skuMapper.insert(sku);
        return sku.getId();
    }
}
