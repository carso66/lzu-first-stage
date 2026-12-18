package com.xingyun.training.product.common.domain.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * <p> @description 统一响应结构。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ApiResponse<T> {
    private int code;
    private String message;
    private T data;

    public static <T> ApiResponse<T> success(T data) { return new ApiResponse<>(0, "success", data); }
    public static <T> ApiResponse<T> success() { return new ApiResponse<>(0, "success", null); }
    public static <T> ApiResponse<T> error(int code, String message) { return new ApiResponse<>(code, message, null); }
}