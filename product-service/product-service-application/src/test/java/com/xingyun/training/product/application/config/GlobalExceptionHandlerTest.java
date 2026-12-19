package com.xingyun.training.product.application.config;

import com.xingyun.training.product.common.api.ApiResponse;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import feign.FeignException;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * <p> @description 全局异常映射测试：503 / 参数解析 / 唯一约束兜底 / 下游鉴权。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void mapsBizCodesIncludingServiceUnavailable() {
        ResponseEntity<ApiResponse<Void>> response =
                handler.handleBiz(new BizException(ProductServiceErrorCode.SERVICE_UNAVAILABLE));
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatusCode());
        assertEquals(503, response.getBody().getCode());

        assertEquals(HttpStatus.CONFLICT,
                handler.handleBiz(new BizException(ProductServiceErrorCode.STOCK_NOT_ENOUGH)).getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST,
                handler.handleBiz(new BizException(ProductServiceErrorCode.CATEGORY_CYCLE)).getStatusCode());
    }

    @Test
    void mapsUniqueConstraintViolationsToContractCodes() {
        ResponseEntity<ApiResponse<Void>> category = handler.handleDuplicate(
                new DuplicateKeyException("Duplicate entry for key uk_category_parent_name"));
        assertEquals(HttpStatus.CONFLICT, category.getStatusCode());
        assertEquals(ProductServiceErrorCode.CATEGORY_NAME_EXISTS.getCode(), category.getBody().getCode());

        ResponseEntity<ApiResponse<Void>> attribute = handler.handleDuplicate(
                new DuplicateKeyException("Duplicate entry for key uk_attribute_category_name"));
        assertEquals(HttpStatus.CONFLICT, attribute.getStatusCode());
        assertEquals(ProductServiceErrorCode.CONFLICT.getCode(), attribute.getBody().getCode());
    }

    @Test
    void mapsMalformedJsonToParamError() {
        ResponseEntity<ApiResponse<Void>> response =
                handler.handleBadRequest(new HttpMessageNotReadableException("bad json"));
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals(ProductServiceErrorCode.PARAM_ERROR.getCode(), response.getBody().getCode());
    }

    @Test
    void mapsFeignAuthAndUnavailableSemantics() {
        FeignException unauthorized = mock(FeignException.class);
        when(unauthorized.status()).thenReturn(401);
        assertEquals(HttpStatus.UNAUTHORIZED, handler.handleFeign(unauthorized).getStatusCode());

        FeignException forbidden = mock(FeignException.class);
        when(forbidden.status()).thenReturn(403);
        assertEquals(HttpStatus.FORBIDDEN, handler.handleFeign(forbidden).getStatusCode());

        FeignException unavailable = mock(FeignException.class);
        when(unavailable.status()).thenReturn(-1);
        ResponseEntity<ApiResponse<Void>> response = handler.handleFeign(unavailable);
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatusCode());
        assertEquals(ProductServiceErrorCode.SERVICE_UNAVAILABLE.getCode(), response.getBody().getCode());
    }
}
