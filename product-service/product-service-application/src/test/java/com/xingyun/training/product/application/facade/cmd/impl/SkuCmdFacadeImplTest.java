package com.xingyun.training.product.application.facade.cmd.impl;

import com.xingyun.training.product.application.facade.domain.SkuDomainFacade;
import com.xingyun.training.product.application.security.UserContext;
import com.xingyun.training.product.client.request.StockDeductRequest;
import com.xingyun.training.product.client.request.StockRestoreRequest;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.common.model.LoginUser;
import com.xingyun.training.product.domain.aggregate.product.entity.SkuDeductRecord;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 单元测试：SkuCmdFacadeImpl（扣减/回补库存），按 AAA 组织。
 */
class SkuCmdFacadeImplTest {

    private final SkuDomainFacade skuDomainFacade = mock(SkuDomainFacade.class);
    private final SkuCmdFacadeImpl facade = new SkuCmdFacadeImpl(skuDomainFacade);

    @AfterEach
    void clearContext() {
        UserContext.clear();
    }

    @Test
    void deductStockWithoutRequestIdShouldRejectBuyer() {
        // Arrange
        UserContext.set(new LoginUser(100L, 200L, "BUYER", "buyer"));
        StockDeductRequest request = new StockDeductRequest();
        request.setQuantity(5);

        // Act & Assert
        BizException ex = assertThrows(BizException.class,
                () -> facade.deductStock(1L, request));
        assertEquals(ProductServiceErrorCode.FORBIDDEN.getCode(), ex.getCode());
        verifyNoInteractions(skuDomainFacade);
    }

    @Test
    void deductStockWithoutRequestIdShouldDelegateForSeller() {
        // Arrange
        UserContext.set(new LoginUser(100L, 300L, "SELLER", "seller"));
        StockDeductRequest request = new StockDeductRequest();
        request.setQuantity(5);
        when(skuDomainFacade.deductStock(1L, 5)).thenReturn(true);

        // Act
        boolean result = facade.deductStock(1L, request);

        // Assert
        assertTrue(result);
        verify(skuDomainFacade).deductStock(1L, 5);
    }

    @Test
    void deductStockWithRequestIdShouldCreateRecord() {
        // Arrange
        UserContext.set(new LoginUser(100L, 200L, "BUYER", "buyer"));
        StockDeductRequest request = new StockDeductRequest();
        request.setQuantity(5);
        request.setDeductRequestId("REQ-1");
        when(skuDomainFacade.deductStock(eq(1L), eq(5), any(SkuDeductRecord.class))).thenReturn(true);

        // Act
        boolean result = facade.deductStock(1L, request);

        // Assert
        assertTrue(result);
        ArgumentCaptor<SkuDeductRecord> captor = ArgumentCaptor.forClass(SkuDeductRecord.class);
        verify(skuDomainFacade).deductStock(eq(1L), eq(5), captor.capture());
        SkuDeductRecord record = captor.getValue();
        assertEquals("REQ-1", record.getDeductRequestId());
        assertEquals(1L, record.getSkuId());
        assertEquals(5, record.getQuantity());
        assertEquals(200L, record.getBuyerId());
        assertEquals(100L, record.getAccountId());
        assertEquals(SkuDeductRecord.STATUS_DEDUCTED, record.getStatus());
    }

    @Test
    void deductStockWithRequestIdWithoutLoginShouldThrowForbidden() {
        // Arrange
        StockDeductRequest request = new StockDeductRequest();
        request.setQuantity(5);
        request.setDeductRequestId("REQ-1");

        // Act & Assert
        BizException ex = assertThrows(BizException.class,
                () -> facade.deductStock(1L, request));
        assertEquals(ProductServiceErrorCode.FORBIDDEN.getCode(), ex.getCode());
        verifyNoInteractions(skuDomainFacade);
    }

    @Test
    void deductStockWithRequestIdShouldRejectSeller() {
        // Arrange
        UserContext.set(new LoginUser(100L, 300L, "SELLER", "seller"));
        StockDeductRequest request = new StockDeductRequest();
        request.setQuantity(5);
        request.setDeductRequestId("REQ-1");

        // Act & Assert
        BizException ex = assertThrows(BizException.class,
                () -> facade.deductStock(1L, request));
        assertEquals(ProductServiceErrorCode.FORBIDDEN.getCode(), ex.getCode());
        verifyNoInteractions(skuDomainFacade);
    }

    @Test
    void deductStockWithRequestIdWithoutUserIdShouldThrowUnauthorized() {
        // Arrange
        UserContext.set(new LoginUser(100L, null, "BUYER", "buyer"));
        StockDeductRequest request = new StockDeductRequest();
        request.setQuantity(5);
        request.setDeductRequestId("REQ-1");

        // Act & Assert
        BizException ex = assertThrows(BizException.class,
                () -> facade.deductStock(1L, request));
        assertEquals(ProductServiceErrorCode.UNAUTHORIZED.getCode(), ex.getCode());
        verifyNoInteractions(skuDomainFacade);
    }

    @Test
    void restoreStockWithoutRequestIdShouldRequireSeller() {
        // Arrange
        UserContext.set(new LoginUser(100L, 200L, "SELLER", "seller"));
        when(skuDomainFacade.restoreStock(1L, 5)).thenReturn(true);

        // Act
        boolean result = facade.restoreStock(1L, restoreRequest(5, null));

        // Assert
        assertTrue(result);
        verify(skuDomainFacade).restoreStock(1L, 5);
    }

    @Test
    void restoreStockWithoutRequestIdShouldRejectBuyer() {
        // Arrange
        UserContext.set(new LoginUser(100L, 200L, "BUYER", "buyer"));

        // Act & Assert
        BizException ex = assertThrows(BizException.class,
                () -> facade.restoreStock(1L, restoreRequest(5, null)));
        assertEquals(ProductServiceErrorCode.FORBIDDEN.getCode(), ex.getCode());
        verify(skuDomainFacade, never()).restoreStock(1L, 5);
    }

    @Test
    void restoreStockWithRequestIdShouldDelegate() {
        // Arrange
        UserContext.set(new LoginUser(100L, 200L, "BUYER", "buyer"));
        SkuDeductRecord record = deductRecord("REQ-1", 200L, SkuDeductRecord.STATUS_DEDUCTED);
        when(skuDomainFacade.findDeductRecord("REQ-1")).thenReturn(Optional.of(record));
        when(skuDomainFacade.restoreStock(1L, 5, record)).thenReturn(true);

        // Act
        boolean result = facade.restoreStock(1L, restoreRequest(5, "REQ-1"));

        // Assert
        assertTrue(result);
        verify(skuDomainFacade).restoreStock(1L, 5, record);
    }

    @Test
    void restoreStockWithRequestIdShouldRejectSeller() {
        // Arrange
        UserContext.set(new LoginUser(100L, 300L, "SELLER", "seller"));

        // Act & Assert
        BizException ex = assertThrows(BizException.class,
                () -> facade.restoreStock(1L, restoreRequest(5, "REQ-1")));
        assertEquals(ProductServiceErrorCode.FORBIDDEN.getCode(), ex.getCode());
        verifyNoInteractions(skuDomainFacade);
    }

    @Test
    void restoreStockWithRequestIdAlreadyRestoredShouldReturnTrue() {
        // Arrange
        UserContext.set(new LoginUser(100L, 200L, "BUYER", "buyer"));
        SkuDeductRecord record = deductRecord("REQ-1", 200L, SkuDeductRecord.STATUS_RESTORED);
        when(skuDomainFacade.findDeductRecord("REQ-1")).thenReturn(Optional.of(record));

        // Act
        boolean result = facade.restoreStock(1L, restoreRequest(5, "REQ-1"));

        // Assert
        assertTrue(result);
        verify(skuDomainFacade, never()).restoreStock(eq(1L), eq(5), any(SkuDeductRecord.class));
    }

    @Test
    void restoreStockWithRequestIdMissingRecordShouldThrowNotFound() {
        // Arrange
        UserContext.set(new LoginUser(100L, 200L, "BUYER", "buyer"));
        when(skuDomainFacade.findDeductRecord("REQ-1")).thenReturn(Optional.empty());

        // Act & Assert
        BizException ex = assertThrows(BizException.class,
                () -> facade.restoreStock(1L, restoreRequest(5, "REQ-1")));
        assertEquals(ProductServiceErrorCode.DEDUCT_RECORD_NOT_FOUND.getCode(), ex.getCode());
        verify(skuDomainFacade, never()).restoreStock(eq(1L), eq(5), any(SkuDeductRecord.class));
    }

    @Test
    void restoreStockWithRequestIdWrongOwnerShouldThrowForbidden() {
        // Arrange
        UserContext.set(new LoginUser(100L, 200L, "BUYER", "buyer"));
        SkuDeductRecord record = deductRecord("REQ-1", 999L, SkuDeductRecord.STATUS_DEDUCTED);
        when(skuDomainFacade.findDeductRecord("REQ-1")).thenReturn(Optional.of(record));

        // Act & Assert
        BizException ex = assertThrows(BizException.class,
                () -> facade.restoreStock(1L, restoreRequest(5, "REQ-1")));
        assertEquals(ProductServiceErrorCode.FORBIDDEN.getCode(), ex.getCode());
        verify(skuDomainFacade, never()).restoreStock(eq(1L), eq(5), any(SkuDeductRecord.class));
    }

    @Test
    void restoreStockWithRequestIdWithoutLoginShouldThrowForbidden() {
        // Act & Assert
        BizException ex = assertThrows(BizException.class,
                () -> facade.restoreStock(1L, restoreRequest(5, "REQ-1")));
        assertEquals(ProductServiceErrorCode.FORBIDDEN.getCode(), ex.getCode());
        verifyNoInteractions(skuDomainFacade);
    }

    private StockRestoreRequest restoreRequest(int quantity, String deductRequestId) {
        StockRestoreRequest request = new StockRestoreRequest();
        request.setQuantity(quantity);
        request.setDeductRequestId(deductRequestId);
        return request;
    }

    private SkuDeductRecord deductRecord(String requestId, Long buyerId, String status) {
        SkuDeductRecord record = new SkuDeductRecord();
        record.setDeductRequestId(requestId);
        record.setSkuId(1L);
        record.setQuantity(5);
        record.setBuyerId(buyerId);
        record.setAccountId(100L);
        record.setStatus(status);
        return record;
    }
}
