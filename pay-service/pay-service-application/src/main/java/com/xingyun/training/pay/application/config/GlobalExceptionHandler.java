package com.xingyun.training.pay.application.config;

import com.xingyun.training.pay.common.api.ApiResponse;
import com.xingyun.training.pay.common.api.ErrorCode;
import com.xingyun.training.pay.common.exception.BizException;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.Set;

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
                .body(ApiResponse.error(e.getCode(), e.getMessage()));
    }

    @ExceptionHandler(DuplicateKeyException.class)
    public ResponseEntity<ApiResponse<Void>> handleDuplicate(DuplicateKeyException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ApiResponse.error(ErrorCode.CONFLICT.getCode(), "数据已存在"));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidation(MethodArgumentNotValidException e) {
        return badRequest(firstBindingMessage(e.getBindingResult()));
    }

    /**
     * 处理 @ModelAttribute 查询参数 VO 的绑定/约束错误。
     * Spring 的 MethodArgumentNotValidException 是 BindException 子类；更具体的处理器仍优先。
     */
    @ExceptionHandler(BindException.class)
    public ResponseEntity<ApiResponse<Void>> handleBind(BindException e) {
        return badRequest(firstBindingMessage(e.getBindingResult()));
    }

    /**
     * 处理请求体无法解析、字段 JSON 类型不匹配或缺少请求体的情况，统一转为 400。
     * 不向客户端返回 Jackson 内部异常细节。
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Void>> handleUnreadableBody(HttpMessageNotReadableException e) {
        return badRequest("请求体格式错误");
    }

    /**
     * 处理查询参数/路径参数类型转换失败，例如 page=abc。
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiResponse<Void>> handleTypeMismatch(MethodArgumentTypeMismatchException e) {
        return badRequest("参数类型错误：" + e.getName());
    }

    /**
     * 缺少必填查询参数时转为 400 PARAM_ERROR，只告知参数名，不透传框架异常细节。
     */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiResponse<Void>> handleMissingParameter(MissingServletRequestParameterException e) {
        return badRequest("缺少必填参数：" + e.getParameterName());
    }

    /**
     * Controller 方法参数校验失败时转为 400 PARAM_ERROR。
     * 统一返回通用提示，避免把方法签名或框架校验对象暴露给客户端。
     */
    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ApiResponse<Void>> handleMethodValidation(HandlerMethodValidationException e) {
        return badRequest(ErrorCode.PARAM_ERROR.getMessage());
    }

    /**
     * 方法级 Bean Validation 抛出的约束异常同样转为 400 PARAM_ERROR，
     * 取第一条可读校验信息作为提示。
     */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiResponse<Void>> handleConstraintViolation(ConstraintViolationException e) {
        String message = e.getConstraintViolations().stream()
                .findFirst()
                .map(violation -> violation.getPropertyPath() + " " + violation.getMessage())
                .orElse(ErrorCode.PARAM_ERROR.getMessage());
        return badRequest(message);
    }

    /**
     * 没有匹配到业务路由时返回标准 HTTP 404，不包装为业务 ApiResponse，也不新增业务错误码。
     * 选修的取消接口没有 Controller 映射，不能落入下面的 Exception 兜底而误报 500。
     */
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<Void> handleNoResource(NoResourceFoundException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
    }

    /**
     * 路径存在但 HTTP 方法不支持时返回标准 405，并保留 Allow 响应头。
     * 路由层错误按已确认的口径只使用 HTTP 状态，不套用业务错误信封。
     */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<Void> handleMethodNotSupported(HttpRequestMethodNotSupportedException e) {
        ResponseEntity.BodyBuilder response = ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED);
        Set<HttpMethod> supported = e.getSupportedHttpMethods();
        if (supported != null && !supported.isEmpty()) {
            response.allow(supported.toArray(HttpMethod[]::new));
        }
        return response.build();
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleOther(Exception e) {
        log.error("unexpected error", e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResponse.error(ErrorCode.INTERNAL_ERROR.getCode(), "系统异常"));
    }

    private HttpStatus toStatus(int code) {
        return switch (code) {
            case 401 -> HttpStatus.UNAUTHORIZED;
            case 403 -> HttpStatus.FORBIDDEN;
            case 404, 5001, 5101 -> HttpStatus.NOT_FOUND;
            case 409, 5102, 5103, 5104 -> HttpStatus.CONFLICT;
            case 500 -> HttpStatus.INTERNAL_SERVER_ERROR;
            case 503 -> HttpStatus.SERVICE_UNAVAILABLE;
            default -> HttpStatus.BAD_REQUEST;
        };
    }

    /** 生成 400 PARAM_ERROR 统一信封。 */
    private ResponseEntity<ApiResponse<Void>> badRequest(String message) {
        return ResponseEntity.badRequest()
                .body(ApiResponse.error(ErrorCode.PARAM_ERROR.getCode(), message));
    }

    /**
     * 从绑定结果中取第一条错误；优先字段错误，拼接字段名与可读消息。
     * 类型转换错误不输出框架内部堆栈或原始参数值。
     */
    private String firstBindingMessage(BindingResult result) {
        FieldError fieldError = result.getFieldErrors().stream().findFirst().orElse(null);
        if (fieldError != null) {
            if (fieldError.isBindingFailure()) {
                return fieldError.getField() + " 参数类型错误";
            }
            return fieldError.getField() + " " + fieldError.getDefaultMessage();
        }
        ObjectError globalError = result.getGlobalErrors().stream().findFirst().orElse(null);
        if (globalError != null) {
            return globalError.getDefaultMessage();
        }
        return ErrorCode.PARAM_ERROR.getMessage();
    }
}
