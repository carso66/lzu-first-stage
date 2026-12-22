package com.xingyun.training.user.application.facade.impl.buyer;

import com.xingyun.training.user.application.facade.cmd.BuyerCmdFacade;
import com.xingyun.training.user.application.facade.query.BuyerQueryFacade;
import com.xingyun.training.user.client.domain.request.account.UpdateStatusRequest;
import com.xingyun.training.user.client.domain.request.buyer.RegisterBuyerRequest;
import com.xingyun.training.user.client.domain.request.buyer.UpdateBuyerRequest;
import com.xingyun.training.user.client.domain.response.buyer.BuyerResponse;
import com.xingyun.training.user.common.domain.dto.PageResult;
import com.xingyun.training.user.common.domain.response.ApiResponse;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * <p> @description 单元测试：BuyerFacadeImplTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-12-22
 **/
class BuyerFacadeImplTest {

    private final BuyerCmdFacade buyerCmdFacade = mock(BuyerCmdFacade.class);
    private final BuyerQueryFacade buyerQueryFacade = mock(BuyerQueryFacade.class);
    private final BuyerFacadeImpl facade = new BuyerFacadeImpl(buyerCmdFacade, buyerQueryFacade);

    @Test
    void shouldWrapRegisterResponse() {
        // Arrange
        RegisterBuyerRequest request = new RegisterBuyerRequest();
        BuyerResponse data = new BuyerResponse();
        data.setBuyerId(1L);
        when(buyerCmdFacade.register(request)).thenReturn(data);

        // Act
        ApiResponse<BuyerResponse> response = facade.register(request);

        // Assert
        assertEquals(0, response.getCode());
        assertSame(data, response.getData());
        verify(buyerCmdFacade).register(request);
    }

    @Test
    void shouldWrapDetailResponse() {
        // Arrange
        BuyerResponse data = new BuyerResponse();
        data.setBuyerId(1L);
        when(buyerQueryFacade.detail(1L)).thenReturn(data);

        // Act
        ApiResponse<BuyerResponse> response = facade.detail(1L);

        // Assert
        assertEquals(0, response.getCode());
        assertSame(data, response.getData());
        verify(buyerQueryFacade).detail(1L);
    }

    @Test
    void shouldWrapPageResponse() {
        // Arrange
        PageResult<BuyerResponse> data = PageResult.of(List.of(), 0L, 1, 10);
        when(buyerQueryFacade.page(1, 10, "买", 1)).thenReturn(data);

        // Act
        ApiResponse<PageResult<BuyerResponse>> response = facade.page(1, 10, "买", 1);

        // Assert
        assertEquals(0, response.getCode());
        assertSame(data, response.getData());
        verify(buyerQueryFacade).page(1, 10, "买", 1);
    }

    @Test
    void shouldWrapUpdateResponse() {
        // Arrange
        UpdateBuyerRequest request = new UpdateBuyerRequest();
        BuyerResponse data = new BuyerResponse();
        data.setBuyerId(1L);
        when(buyerCmdFacade.update(1L, request)).thenReturn(data);

        // Act
        ApiResponse<BuyerResponse> response = facade.update(1L, request);

        // Assert
        assertEquals(0, response.getCode());
        assertSame(data, response.getData());
        verify(buyerCmdFacade).update(1L, request);
    }

    @Test
    void shouldUpdateStatusAndWrapEmptySuccessResponse() {
        // Arrange
        UpdateStatusRequest request = new UpdateStatusRequest();
        request.setStatus(0);

        // Act
        ApiResponse<Void> response = facade.updateStatus(1L, request);

        // Assert
        assertEquals(0, response.getCode());
        assertNull(response.getData());
        verify(buyerCmdFacade).updateStatus(1L, 0);
        verifyNoInteractions(buyerQueryFacade);
    }
}
