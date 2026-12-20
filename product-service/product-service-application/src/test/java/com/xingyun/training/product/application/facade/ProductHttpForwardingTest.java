package com.xingyun.training.product.application.facade;

import com.xingyun.training.product.application.controller.ProductController;
import com.xingyun.training.product.application.domain.request.product.ProductCreateRequestVO;
import com.xingyun.training.product.application.facade.cmd.AttributeTemplateCmdFacade;
import com.xingyun.training.product.application.facade.cmd.CategoryCmdFacade;
import com.xingyun.training.product.application.facade.cmd.ProductCmdFacade;
import com.xingyun.training.product.application.facade.query.AttributeTemplateQueryFacade;
import com.xingyun.training.product.application.facade.query.CategoryQueryFacade;
import com.xingyun.training.product.application.facade.query.ProductQueryFacade;
import com.xingyun.training.product.client.facade.ProductFacade;
import com.xingyun.training.product.client.request.ProductCreateRequest;
import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.common.api.ApiResponse;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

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
