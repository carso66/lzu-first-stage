package com.xingyun.training.product.common.model;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;

import java.util.Objects;

/**
 * <p> @description 通用启停枚举。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
public enum CommonStatus {
    ENABLED(1),
    DISABLED(0);

    private final int code;
    CommonStatus(int code) { this.code = code; }
    public int getCode() { return code; }
    /**
     * 按状态码解析启停状态。
     *
     * @param code 状态码，1 为启用，0 为禁用
     * @return 对应的启停状态
     * @throws BizException 状态码为空或超出允许范围时抛出参数错误
     */
    public static CommonStatus from(Integer code) {
        if (Objects.equals(code, ENABLED.code)) {
            return ENABLED;
        }
        if (Objects.equals(code, DISABLED.code)) {
            return DISABLED;
        }
        throw new BizException(ErrorCode.PARAM_ERROR, "启停状态只能为 0 或 1");
    }
}
