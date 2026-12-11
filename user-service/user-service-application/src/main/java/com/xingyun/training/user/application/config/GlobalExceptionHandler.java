package com.xingyun.training.user.application.config;

import com.xingyun.training.user.common.util.ResponseUtil;

import com.xingyun.training.user.common.domain.response.ApiResponse;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.common.exception.BizException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * <p> @description Web/异常配置。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BizException.class)
    public ResponseEntity<ApiResponse<Void>> handleBiz(BizException e) {
        return ResponseEntity.status(toStatus(e.getCode()))
                .body(ResponseUtil.error(e.getCode(), e.getMessage()));
    }

    @ExceptionHandler(DuplicateKeyException.class)
    public ResponseEntity<ApiResponse<Void>> handleDuplicate(DuplicateKeyException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ResponseUtil.error(UserServiceErrorCode.DUPLICATE_ACCOUNT_OR_PHONE));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidation(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(err -> err.getField() + " " + err.getDefaultMessage())
                .orElse(UserServiceErrorCode.PARAM_ERROR.getMessage());
        return ResponseEntity.badRequest()
                .body(ResponseUtil.error(UserServiceErrorCode.PARAM_ERROR.getCode(), message));
    }

    /** 返回查询参数或路径参数类型不合法的业务响应。 */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiResponse<Void>> handleArgumentTypeMismatch(MethodArgumentTypeMismatchException e) {
        return ResponseEntity.badRequest().body(ResponseUtil.error(UserServiceErrorCode.PARAM_ERROR));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleOther(Exception e) {
        log.error("unexpected error", e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ResponseUtil.error(UserServiceErrorCode.INTERNAL_ERROR));
    }

    private HttpStatus toStatus(int code) {
        if (code == UserServiceErrorCode.UNAUTHORIZED.getCode()
                || code == UserServiceErrorCode.LOGIN_FAILED.getCode()) {
            return HttpStatus.UNAUTHORIZED;
        }
        if (code == UserServiceErrorCode.FORBIDDEN.getCode()
                || code == UserServiceErrorCode.ACCOUNT_DISABLED.getCode()
                || code == UserServiceErrorCode.BUYER_DISABLED.getCode()
                || code == UserServiceErrorCode.SELLER_DISABLED.getCode()) {
            return HttpStatus.FORBIDDEN;
        }
        if (code == UserServiceErrorCode.NOT_FOUND.getCode()
                || code == UserServiceErrorCode.BUYER_NOT_FOUND.getCode()
                || code == UserServiceErrorCode.SELLER_NOT_FOUND.getCode()) {
            return HttpStatus.NOT_FOUND;
        }
        if (code == UserServiceErrorCode.CONFLICT.getCode()
                || code == UserServiceErrorCode.ACCOUNT_EXISTS.getCode()
                || code == UserServiceErrorCode.PHONE_EXISTS.getCode()
                || code == UserServiceErrorCode.DUPLICATE_ACCOUNT_OR_PHONE.getCode()) {
            return HttpStatus.CONFLICT;
        }
        if (code == UserServiceErrorCode.INTERNAL_ERROR.getCode()) {
            return HttpStatus.INTERNAL_SERVER_ERROR;
        }
        return HttpStatus.BAD_REQUEST;
    }
}
