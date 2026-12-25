package com.xingyun.training.pay.application.config;

import com.xingyun.training.pay.common.domain.response.ApiResponse;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.common.util.ResponseUtil;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * <p> @description 将支付业务与请求处理异常映射为 HTTP 响应。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /** 按业务错误码映射 HTTP 状态。 */
    @ExceptionHandler(BizException.class)
    public ResponseEntity<ApiResponse<Void>> handleBiz(BizException e) {
        return ResponseEntity.status(toStatus(e.getErrorCode()))
                .body(ResponseUtil.error(e.getCode(), e.getMessage()));
    }

    /** 返回数据库唯一键冲突。 */
    @ExceptionHandler(DuplicateKeyException.class)
    public ResponseEntity<ApiResponse<Void>> handleDuplicate(DuplicateKeyException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ResponseUtil.error(PayServiceErrorCode.CONFLICT.getCode(), "数据已存在"));
    }

    /** 返回请求字段的首条校验错误。 */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidation(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(err -> err.getField() + " " + err.getDefaultMessage())
                .orElse(PayServiceErrorCode.PARAM_ERROR.getMessage());
        return ResponseEntity.badRequest().body(ResponseUtil.error(PayServiceErrorCode.PARAM_ERROR.getCode(), message));
    }

    /** 将请求体格式、参数类型和方法参数校验错误映射为参数错误。 */
    @ExceptionHandler({
            HttpMessageNotReadableException.class,
            MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class,
            ConstraintViolationException.class,
            HandlerMethodValidationException.class
    })
    public ResponseEntity<ApiResponse<Void>> handleMalformedRequest() {
        return ResponseEntity.badRequest().body(ResponseUtil.error(PayServiceErrorCode.PARAM_ERROR));
    }

    /** 记录未预期异常并返回统一的系统错误。 */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleOther(Exception e) {
        log.error("unexpected error", e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ResponseUtil.error(PayServiceErrorCode.INTERNAL_ERROR));
    }

    private HttpStatus toStatus(PayServiceErrorCode errorCode) {
        return switch (errorCode) {
            case UNAUTHORIZED -> HttpStatus.UNAUTHORIZED;
            case FORBIDDEN -> HttpStatus.FORBIDDEN;
            case NOT_FOUND, ORDER_NOT_FOUND, PAYMENT_NOT_FOUND -> HttpStatus.NOT_FOUND;
            case CONFLICT, STOCK_NOT_ENOUGH, DUPLICATE_PAY, INVALID_STATUS -> HttpStatus.CONFLICT;
            case INTERNAL_ERROR -> HttpStatus.INTERNAL_SERVER_ERROR;
            case SUCCESS -> HttpStatus.OK;
            case PARAM_ERROR -> HttpStatus.BAD_REQUEST;
        };
    }
}
