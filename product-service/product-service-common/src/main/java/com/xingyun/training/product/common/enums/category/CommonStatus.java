package com.xingyun.training.product.common.enums.category;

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
    public static CommonStatus from(Integer code) { return code != null && code == 1 ? ENABLED : DISABLED; }
}