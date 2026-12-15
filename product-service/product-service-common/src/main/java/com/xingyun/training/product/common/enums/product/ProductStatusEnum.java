package com.xingyun.training.product.common.enums.product;

import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;

/**
 * <p> @description 商品售卖状态枚举：code 与落库值、契约值保持一致，领域对象只持有 code。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public enum ProductStatusEnum {

    DRAFT("DRAFT", "草稿"),
    ON("ON", "已上架"),
    OFF("OFF", "已下架");

    /** 状态码，落库与跨层传递只用它 */
    private final String code;
    /** 文案，仅用于展示与日志 */
    private final String message;

    ProductStatusEnum(String code, String message) {
        this.code = code;
        this.message = message;
    }

    /**
     * 获取状态码。
     */
    public String getCode() {
        return code;
    }

    /**
     * 获取状态文案。
     */
    public String getMessage() {
        return message;
    }

    /**
     * 从状态码解析；null 或空白表示未传（返回 null），非法值统一抛业务异常。
     */
    public static ProductStatusEnum from(String code) {
        if (code == null || code.isBlank()) {
            return null;
        }
        for (ProductStatusEnum status : values()) {
            if (status.code.equalsIgnoreCase(code.trim())) {
                return status;
            }
        }
        throw new BizException(ProductServiceErrorCode.PRODUCT_STATUS_INVALID);
    }
}
