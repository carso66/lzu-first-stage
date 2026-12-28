package com.xingyun.training.pay.common.enums.order;

import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;

/**
 * <p> @description 库存回补状态。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
public enum StockRestoreStatusEnum {
    /** 无需回补 */
    NONE("NONE"),
    /** 等待确认回补 */
    PENDING("PENDING"),
    /** 已确认回补成功 */
    SUCCESS("SUCCESS");

    /** 与对外契约一致的字符串编码 */
    private final String code;

    StockRestoreStatusEnum(String code) {
        this.code = code;
    }

    /** 获取字符串编码。 */
    public String getCode() {
        return code;
    }

    /** 按精确编码解析，空值和未知值均视为参数错误。 */
    public static StockRestoreStatusEnum from(String code) {
        for (StockRestoreStatusEnum value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        throw new BizException(PayServiceErrorCode.PARAM_ERROR);
    }
}
