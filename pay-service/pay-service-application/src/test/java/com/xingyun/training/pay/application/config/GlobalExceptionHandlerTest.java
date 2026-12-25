package com.xingyun.training.pay.application.config;

import com.xingyun.training.pay.common.api.ApiResponse;
import com.xingyun.training.pay.common.api.ErrorCode;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MissingServletRequestParameterException;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 入口参数类异常到 400 PARAM_ERROR 统一信封的映射测试。
 *
 * <p>这些异常在当前控制器上不一定能直接触发，因此直接调用处理器验证状态码与业务码，
 * 路由层 404/405 的真实 HTTP 行为由服务端集成测试覆盖。</p>
 */
class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void missingQueryParameterShouldBecomeParamErrorBadRequest() {
        ResponseEntity<ApiResponse<Void>> response = handler.handleMissingParameter(
                new MissingServletRequestParameterException("page", "int"));

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        ApiResponse<Void> body = response.getBody();
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), body.getCode());
        assertEquals("缺少必填参数：page", body.getMessage());
    }

    @Test
    void constraintViolationShouldUseFirstViolationMessageAsParamError() {
        @SuppressWarnings("unchecked")
        ConstraintViolation<Object> violation = mock(ConstraintViolation.class);
        when(violation.getPropertyPath()).thenReturn(mock(Path.class));
        when(violation.getMessage()).thenReturn("页码必须大于 0");

        ResponseEntity<ApiResponse<Void>> response = handler.handleConstraintViolation(
                new ConstraintViolationException(Set.of(violation)));

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        ApiResponse<Void> body = response.getBody();
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), body.getCode());
        assertTrue(body.getMessage().contains("页码必须大于 0"),
                "应保留第一条校验提示，实际 message=" + body.getMessage());
    }
}
