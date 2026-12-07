package com.xingyun.training.user.common.enums.buyer;

import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;

/**
 * <p> @description 买家合作状态枚举。
 *
 * @author : 训练项目组
 * @date : 2026-11-30
 **/
public enum CooperationStatusEnum {

    IN_PROGRESS(1),
    TERMINATED(2);

    /** 状态码 */
    private final int code;

    CooperationStatusEnum(int code) {
        this.code = code;
    }

    /**
     * 获取合作状态码。
     */
    public int getCode() {
        return code;
    }

    /**
     * 从状态码解析；未知值统一抛业务异常。
     */
    public static CooperationStatusEnum from(Integer code) {
        if (code == null) {
            return null;
        }
        for (CooperationStatusEnum status : values()) {
            if (status.code == code) {
                return status;
            }
        }
        throw new BizException(UserServiceErrorCode.COOPERATION_STATUS_INVALID);
    }
}
