package com.xingyun.training.product.server.facade;

import com.xingyun.training.product.application.facade.domain.SkuDomainFacade;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.domain.model.product.Sku;
import com.xingyun.training.product.domain.model.product.valueobject.Price;
import com.xingyun.training.product.domain.model.product.valueobject.Stock;
import com.xingyun.training.product.domain.repository.SkuRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class SkuDomainFacadeTest {

    @Autowired
    private SkuDomainFacade skus;

    @Autowired
    private SkuRepository repository;

    private Long saveSku(CommonStatus status) {
        Sku sku = new Sku();
        sku.setProductId(1L);
        sku.setSpec("红色-M");
        sku.setPrice(Price.of(9900L));
        sku.setStock(Stock.of(1));
        sku.setStatus(status.getCode());
        return repository.save(sku).getId();
    }

    @Test
    void shouldReadCurrentStockAndRefuseSecondDeduction() {
        Long id = saveSku(CommonStatus.ENABLED);
        assertEquals(9900L, skus.getById(id).getPrice().getValue());
        assertEquals(1, skus.getById(id).getStock().getValue());
        assertTrue(skus.deductStock(id, 1));
        assertFalse(skus.deductStock(id, 1));
        assertEquals(0, skus.getById(id).getStock().getValue());
    }

    @Test
    void shouldReportMissingSku() {
        BizException error = assertThrows(BizException.class, () -> skus.getById(Long.MAX_VALUE));
        assertEquals(ErrorCode.SKU_NOT_FOUND.getCode(), error.getCode());
    }

    @Test
    void shouldRejectDisabledSkuWithoutChangingStock() {
        Long id = saveSku(CommonStatus.DISABLED);
        assertFalse(skus.deductStock(id, 1));
        assertEquals(1, skus.getById(id).getStock().getValue());
    }

    @Test
    void shouldRejectInvalidQuantityWithoutChangingStock() {
        Long id = saveSku(CommonStatus.ENABLED);
        BizException error = assertThrows(BizException.class, () -> skus.deductStock(id, -1));
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), error.getCode());
        assertEquals(1, skus.getById(id).getStock().getValue());
    }
}
