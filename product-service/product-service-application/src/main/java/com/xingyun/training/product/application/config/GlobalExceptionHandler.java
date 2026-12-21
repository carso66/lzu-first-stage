package com.xingyun.training.product.application.config;

import com.xingyun.training.product.common.api.ApiResponse;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import feign.FeignException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import jakarta.validation.ConstraintViolationException;

/**
 * <p> @description 全局异常处理：错误码到 HTTP 映射、参数解析异常与唯一约束兜底。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BizException.class)
    public ResponseEntity<ApiResponse<Void>> handleBiz(BizException e) {
        return ResponseEntity.status(toStatus(e.getCode()))
                .body(ApiResponse.error(e.getCode(), messageFor(e.getCode())));
    }

    @ExceptionHandler(DuplicateKeyException.class)
    public ResponseEntity<ApiResponse<Void>> handleDuplicate(DuplicateKeyException e) {
        String message = rootMessage(e).toLowerCase();
        ProductServiceErrorCode error = message.contains("uk_category_parent_name")
                ? ProductServiceErrorCode.CATEGORY_NAME_EXISTS
                : ProductServiceErrorCode.CONFLICT;
        return ResponseEntity.status(toStatus(error.getCode()))
                .body(ApiResponse.error(error.getCode(), error.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidation(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .findFirst().map(err -> err.getField() + " " + err.getDefaultMessage())
                .orElse(ProductServiceErrorCode.PARAM_ERROR.getMessage());
        return badRequest(message);
    }

    @ExceptionHandler(BindException.class)
    public ResponseEntity<ApiResponse<Void>> handleBind(BindException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .findFirst().map(err -> err.getField() + " " + err.getDefaultMessage())
                .orElse(ProductServiceErrorCode.PARAM_ERROR.getMessage());
        return badRequest(message);
    }

    @ExceptionHandler({
            HttpMessageNotReadableException.class,
            MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class,
            ConstraintViolationException.class
    })
    public ResponseEntity<ApiResponse<Void>> handleBadRequest(Exception e) {
        return badRequest(ProductServiceErrorCode.PARAM_ERROR.getMessage());
    }

    @ExceptionHandler(FeignException.class)
    public ResponseEntity<ApiResponse<Void>> handleFeign(FeignException e) {
        ProductServiceErrorCode error;
        if (e.status() == ProductServiceErrorCode.UNAUTHORIZED.getCode()) {
            error = ProductServiceErrorCode.UNAUTHORIZED;
        } else if (e.status() == ProductServiceErrorCode.FORBIDDEN.getCode()) {
            error = ProductServiceErrorCode.FORBIDDEN;
        } else {
            error = ProductServiceErrorCode.SERVICE_UNAVAILABLE;
        }
        return ResponseEntity.status(toStatus(error.getCode()))
                .body(ApiResponse.error(error.getCode(), error.getMessage()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleOther(Exception e) {
        log.error("unexpected error", e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResponse.error(ProductServiceErrorCode.INTERNAL_ERROR.getCode(),
                        ProductServiceErrorCode.INTERNAL_ERROR.getMessage()));
    }

    private ResponseEntity<ApiResponse<Void>> badRequest(String message) {
        return ResponseEntity.badRequest()
                .body(ApiResponse.error(ProductServiceErrorCode.PARAM_ERROR.getCode(), message));
    }

    private String rootMessage(Throwable throwable) {
        Throwable current = throwable;
        while (current.getCause() != null) {
            current = current.getCause();
        }
        return current.getMessage() == null ? "" : current.getMessage();
    }

    private String messageFor(int code) {
        for (ProductServiceErrorCode error : ProductServiceErrorCode.values()) {
            if (error.getCode() == code) {
                return error.getMessage();
            }
        }
        return ProductServiceErrorCode.PARAM_ERROR.getMessage();
    }

    private HttpStatus toStatus(int code) {
        return switch (code) {
            case 401 -> HttpStatus.UNAUTHORIZED;
            case 403 -> HttpStatus.FORBIDDEN;
            case 503 -> HttpStatus.SERVICE_UNAVAILABLE;
            case 404, 4001, 4101, 4201 -> HttpStatus.NOT_FOUND;
            case 409, 4002, 4202 -> HttpStatus.CONFLICT;
            case 500 -> HttpStatus.INTERNAL_SERVER_ERROR;
            default -> HttpStatus.BAD_REQUEST;
        };
    }
}
