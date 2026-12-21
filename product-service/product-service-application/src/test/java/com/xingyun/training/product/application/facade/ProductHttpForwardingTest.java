package com.xingyun.training.product.application.facade;

import com.xingyun.training.product.application.controller.ProductController;
import com.xingyun.training.product.application.domain.request.product.ProductCreateRequestVO;
import com.xingyun.training.product.application.domain.request.product.ProductPageRequestVO;
import com.xingyun.training.product.application.facade.cmd.AttributeTemplateCmdFacade;
import com.xingyun.training.product.application.facade.cmd.CategoryCmdFacade;
import com.xingyun.training.product.application.facade.cmd.ProductCmdFacade;
import com.xingyun.training.product.application.facade.query.AttributeTemplateQueryFacade;
import com.xingyun.training.product.application.facade.query.CategoryQueryFacade;
import com.xingyun.training.product.application.facade.query.ProductQueryFacade;
import com.xingyun.training.product.client.facade.ProductFacade;
import com.xingyun.training.product.client.request.ProductCreateRequest;
import com.xingyun.training.product.client.request.ProductPageRequest;
import com.xingyun.training.product.client.request.StockDeductRequest;
import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.client.response.SkuResponse;
import com.xingyun.training.product.common.api.ApiResponse;
import com.xingyun.training.product.common.api.PageResult;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** 验证门面只薄转发、Controller 只转换 VO，不吞错误或改写响应信封。 */
@ExtendWith(MockitoExtension.class)
class ProductHttpForwardingTest {
    @Mock private CategoryCmdFacade categoryCmd;
    @Mock private CategoryQueryFacade categoryQuery;
    @Mock private AttributeTemplateCmdFacade templateCmd;
    @Mock private AttributeTemplateQueryFacade templateQuery;
    @Mock private ProductCmdFacade productCmd;
    @Mock private ProductQueryFacade productQuery;
    @Mock private ProductFacade remoteFacade;
    private ProductFacadeImpl facade;

    /** 所有真实业务依赖在本单测中用 Mock 控制，HTTP 集成另行验证真实链。 */
    @BeforeEach
    void setUp() {
        facade = new ProductFacadeImpl(categoryCmd, categoryQuery, templateCmd, templateQuery,
                productCmd, productQuery);
    }

    /** 内部两个入口只转发原编号/请求并包装结果，库存冲突或查询异常不变成成功。 */
    @Test
    void facadeForwardsInternalSkuUseCasesAndPreservesFailures() {
        SkuResponse sku = new SkuResponse();
        StockDeductRequest request = new StockDeductRequest();
        request.setQuantity(1);
        when(productQuery.getSku(20L)).thenReturn(sku);
        when(productCmd.deductStock(20L, request)).thenReturn(true);
        assertSame(sku, facade.getSku(20L).getData());
        ApiResponse<Boolean> result = facade.deductStock(20L, request);
        assertEquals(0, result.getCode());
        assertEquals("success", result.getMessage());
        assertEquals(Boolean.TRUE, result.getData());
        BizException missing = new BizException(ErrorCode.SKU_NOT_FOUND);
        BizException conflict = new BizException(ErrorCode.STOCK_NOT_ENOUGH);
        when(productQuery.getSku(20L)).thenThrow(missing);
        when(productCmd.deductStock(20L, request)).thenThrow(conflict);
        assertSame(missing, assertThrows(BizException.class, () -> facade.getSku(20L)));
        assertSame(conflict, assertThrows(BizException.class, () -> facade.deductStock(20L, request)));
        verify(productQuery, times(2)).getSku(20L);
        verify(productCmd, times(2)).deductStock(20L, request);
        verifyNoMoreInteractions(productQuery, productCmd);
        verifyNoInteractions(categoryCmd, categoryQuery, templateCmd, templateQuery);
    }

    /** 无业务数据需要转换时，Controller返回原信封，不把错误或null data重写为成功。 */
    @Test
    void controllerPreservesShelfEnvelopesAndPropagatesFailures() {
        ApiResponse<Void> onResponse = new ApiResponse<>(123, "上架消息", null);
        ApiResponse<Void> offResponse = new ApiResponse<>(456, "下架消息", null);
        when(remoteFacade.onShelf(20L)).thenReturn(onResponse);
        when(remoteFacade.offShelf(20L)).thenReturn(offResponse);
        ProductController controller = new ProductController(remoteFacade);
        assertSame(onResponse, controller.onShelf(20L));
        assertSame(offResponse, controller.offShelf(20L));
        BizException failure = new BizException(ErrorCode.USER_SERVICE_UNAVAILABLE);
        when(remoteFacade.onShelf(20L)).thenThrow(failure);
        when(remoteFacade.offShelf(20L)).thenThrow(failure);
        assertSame(failure, assertThrows(BizException.class, () -> controller.onShelf(20L)));
        assertSame(failure, assertThrows(BizException.class, () -> controller.offShelf(20L)));
        verify(remoteFacade, times(2)).onShelf(20L);
        verify(remoteFacade, times(2)).offShelf(20L);
        verifyNoMoreInteractions(remoteFacade);
    }

    /** 上下架门面仅薄转发Cmd，成功信封data=null；失败原样传播，不自行放行。 */
    @Test
    void facadeForwardsShelfCommandsWithNullSuccessDataAndPreservesFailure() {
        var on = facade.onShelf(20L);
        var off = facade.offShelf(20L);
        assertEquals(0, on.getCode());
        assertEquals(0, off.getCode());
        assertNull(on.getData());
        assertNull(off.getData());
        verify(productCmd).onShelf(20L);
        verify(productCmd).offShelf(20L);
        BizException failure = new BizException(ErrorCode.FORBIDDEN);
        doThrow(failure).when(productCmd).onShelf(20L);
        doThrow(failure).when(productCmd).offShelf(20L);
        assertSame(failure, assertThrows(BizException.class, () -> facade.onShelf(20L)));
        assertSame(failure, assertThrows(BizException.class, () -> facade.offShelf(20L)));
        verifyNoInteractions(productQuery, categoryCmd, categoryQuery, templateCmd, templateQuery);
    }

    /** 分页只委托已审阅 Query，错误直接向外传播，不转换为空页。 */
    @Test
    void facadeForwardsPageAndPropagatesFailure() {
        ProductPageRequest request = new ProductPageRequest();
        var page = PageResult.<ProductResponse>of(List.of(), 35, 9, 10);
        when(productQuery.page(request)).thenReturn(page);
        var result = facade.page(request);
        assertEquals(0, result.getCode());
        assertSame(page, result.getData());
        BizException failure = new BizException(ErrorCode.PARAM_ERROR);
        when(productQuery.page(request)).thenThrow(failure);
        assertSame(failure, assertThrows(BizException.class, () -> facade.page(request)));
        verifyNoInteractions(productCmd, categoryCmd, categoryQuery, templateCmd, templateQuery);
    }

    /** HTTP 转换保留信封、空页总数和类目条件，不把客户端分页对象直接返回。 */
    @Test
    void controllerConvertsPageAndPreservesEnvelope() {
        ProductPageRequestVO vo = new ProductPageRequestVO();
        vo.setPage(9);
        vo.setCategoryId(999L);
        vo.setKeyword(" 关键词 ");
        when(remoteFacade.page(any())).thenReturn(new ApiResponse<>(123, "分页消息",
                PageResult.of(List.of(), 35, 9, 10)));
        var result = new ProductController(remoteFacade).page(vo);
        assertEquals(123, result.getCode());
        assertEquals("分页消息", result.getMessage());
        assertEquals(35, result.getData().getTotal());
        assertEquals(9, result.getData().getPage());
        assertTrue(result.getData().getList().isEmpty());
        ArgumentCaptor<ProductPageRequest> captor = ArgumentCaptor.forClass(ProductPageRequest.class);
        verify(remoteFacade).page(captor.capture());
        assertEquals(999L, captor.getValue().getCategoryId());
        assertEquals(" 关键词 ", captor.getValue().getKeyword());
        when(remoteFacade.page(any())).thenReturn(new ApiResponse<>(456, "无数据", null));
        assertNull(new ProductController(remoteFacade).page(vo).getData());
    }

    /** 不重新构造业务请求，不访问其他聚合用例。 */
    @Test
    void facadeForwardsCreateAndWrapsExactResult() {
        ProductCreateRequest request = new ProductCreateRequest();
        ProductResponse product = new ProductResponse();
        when(productCmd.create(request)).thenReturn(product);
        ApiResponse<ProductResponse> result = facade.createProduct(request);
        assertEquals(0, result.getCode());
        assertEquals("success", result.getMessage());
        assertSame(product, result.getData());
        verify(productCmd).create(request);
        verifyNoMoreInteractions(productCmd);
        verifyNoInteractions(productQuery, categoryCmd, categoryQuery, templateCmd, templateQuery);
    }

    /** 只委托详情 Query，不远程解析卖家。 */
    @Test
    void facadeForwardsDetailAndWrapsExactResult() {
        ProductResponse product = new ProductResponse();
        when(productQuery.detail(20L)).thenReturn(product);
        assertSame(product, facade.detail(20L).getData());
        verify(productQuery).detail(20L);
        verifyNoMoreInteractions(productQuery);
        verifyNoInteractions(productCmd, categoryCmd, categoryQuery, templateCmd, templateQuery);
    }

    /** 业务异常原样传播给统一异常处理器，不包装成200成功。 */
    @Test
    void facadePropagatesCreateAndDetailFailures() {
        ProductCreateRequest request = new ProductCreateRequest();
        BizException unavailable = new BizException(ErrorCode.USER_SERVICE_UNAVAILABLE);
        BizException missing = new BizException(ErrorCode.PRODUCT_NOT_FOUND);
        when(productCmd.create(request)).thenThrow(unavailable);
        when(productQuery.detail(20L)).thenThrow(missing);
        assertSame(unavailable, assertThrows(BizException.class, () -> facade.createProduct(request)));
        assertSame(missing, assertThrows(BizException.class, () -> facade.detail(20L)));
    }

    /** 故意使用非默认信封，防止 Controller 用 success() 静默重置 code/message。 */
    @Test
    void controllerConvertsCreateInputAndPreservesEnvelope() {
        ProductCreateRequestVO vo = new ProductCreateRequestVO();
        vo.setName(" 商品 ");
        vo.setCategoryId(10L);
        ProductResponse product = new ProductResponse();
        product.setId(20L);
        when(remoteFacade.createProduct(any())).thenReturn(new ApiResponse<>(123, "原消息", product));
        var result = new ProductController(remoteFacade).create(vo);
        assertEquals(123, result.getCode());
        assertEquals("原消息", result.getMessage());
        assertEquals(20L, result.getData().getId());
        ArgumentCaptor<ProductCreateRequest> request = ArgumentCaptor.forClass(ProductCreateRequest.class);
        verify(remoteFacade).createProduct(request.capture());
        assertEquals(" 商品 ", request.getValue().getName());
        assertEquals(10L, request.getValue().getCategoryId());
        verifyNoMoreInteractions(remoteFacade);
    }

    /** 空 data 与错误信封不应被输出转换器捏造为一个商品对象。 */
    @Test
    void controllerPreservesDetailEnvelopeAndNullData() {
        when(remoteFacade.detail(20L)).thenReturn(new ApiResponse<>(456, "详情消息", null));
        var result = new ProductController(remoteFacade).detail(20L);
        assertEquals(456, result.getCode());
        assertEquals("详情消息", result.getMessage());
        assertNull(result.getData());
        verify(remoteFacade).detail(20L);
        verifyNoMoreInteractions(remoteFacade);
    }
}
