package com.xingyun.training.product.common.domain.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * <p> @description 统一响应结构。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ApiResponse<T> {
    /** 响应码。 */
    private int code;
    /** 响应提示。 */
    private String message;
    /** 响应数据。 */
    private T data;
}
