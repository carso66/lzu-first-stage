package com.xingyun.training.product.application.config;

import com.xingyun.training.product.common.domain.response.ApiResponse;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.common.util.ResponseUtil;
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
 * <p> @description 将商品服务异常转换为统一响应。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /** 映射领域业务异常。 */
    @ExceptionHandler(BizException.class)
    public ResponseEntity<ApiResponse<Void>> handleBiz(BizException e) {
        return ResponseEntity.status(toStatus(e.getErrorCode()))
                .body(ResponseUtil.error(e.getErrorCode()));
    }

    /** 映射唯一索引冲突。 */
    @ExceptionHandler(DuplicateKeyException.class)
    public ResponseEntity<ApiResponse<Void>> handleDuplicate(DuplicateKeyException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ResponseUtil.error(ProductServiceErrorCode.CONFLICT.getCode(), "数据已存在"));
    }

    /** 返回首个参数校验错误。 */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidation(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .findFirst().map(err -> err.getField() + " " + err.getDefaultMessage()).orElse("参数错误");
        return ResponseEntity.badRequest().body(ResponseUtil.error(ProductServiceErrorCode.PARAM_ERROR.getCode(), message));
    }

    /** 请求体格式和路径或查询参数类型错误。 */
    @ExceptionHandler({
            HttpMessageNotReadableException.class,
            MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class,
            ConstraintViolationException.class,
            HandlerMethodValidationException.class
    })
    public ResponseEntity<ApiResponse<Void>> handleMalformedRequest() {
        return ResponseEntity.badRequest().body(ResponseUtil.error(ProductServiceErrorCode.PARAM_ERROR));
    }

    /** 记录未预期异常并返回系统错误。 */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleOther(Exception e) {
        log.error("unexpected error", e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ResponseUtil.error(ProductServiceErrorCode.INTERNAL_ERROR));
    }

    private HttpStatus toStatus(ProductServiceErrorCode error) {
        return switch (error) {
            case SUCCESS -> HttpStatus.OK;
            case UNAUTHORIZED -> HttpStatus.UNAUTHORIZED;
            case FORBIDDEN -> HttpStatus.FORBIDDEN;
            case NOT_FOUND, CATEGORY_NOT_FOUND, PRODUCT_NOT_FOUND, SKU_NOT_FOUND -> HttpStatus.NOT_FOUND;
            case CONFLICT, CATEGORY_NAME_EXISTS, STOCK_NOT_ENOUGH -> HttpStatus.CONFLICT;
            case INTERNAL_ERROR -> HttpStatus.INTERNAL_SERVER_ERROR;
            case PARAM_ERROR, CATEGORY_CYCLE, ATTRIBUTE_REQUIRED -> HttpStatus.BAD_REQUEST;
        };
    }
}
