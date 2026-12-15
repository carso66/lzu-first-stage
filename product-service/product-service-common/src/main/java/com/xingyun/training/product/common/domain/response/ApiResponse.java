package com.xingyun.training.product.common.domain.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * <p> @description 统一响应数据结构，只承载数据；构造逻辑统一放 ResponseUtil。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ApiResponse<T> {

    /** 业务码 */
    private int code;
    /** 提示信息 */
    private String message;
    /** 数据 */
    private T data;
}
