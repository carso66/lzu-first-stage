package com.xingyun.training.product.common.enums.user;

import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;

/**
 * <p> @description 用户身份类型枚举：BUYER / SELLER。
 * <p> token 中 role 字段按本枚举名称传递；本枚举是 user-service common 中
 * {@code com.xingyun.training.user.common.enums.account.UserTypeEnum} 的本地镜像，
 * 为避免 Application 层直接依赖 user-service 包（DDD 依赖方向），在 product-common 重新声明一份，
 * 取值必须与上游保持一致。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public enum UserTypeEnum {
    BUYER,
    SELLER;

    /**
     * 从字符串解析身份类型；空值或非法值统一按未授权处理。
     */
    public static UserTypeEnum from(String value) {
        if (value == null || value.isBlank()) {
            throw new BizException(ProductServiceErrorCode.UNAUTHORIZED);
        }
        try {
            return UserTypeEnum.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BizException(ProductServiceErrorCode.UNAUTHORIZED);
        }
    }
}
