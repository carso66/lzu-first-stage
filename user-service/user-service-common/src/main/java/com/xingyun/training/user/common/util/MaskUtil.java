package com.xingyun.training.user.common.util;

import com.xingyun.training.user.common.domain.constants.PhoneConstants;

/**
 * <p> @description 脱敏工具类。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
public final class MaskUtil {

    private MaskUtil() {
    }

    /**
     * 手机号脱敏：合法 11 位保留前 3 位和后 4 位；非法或历史脏号统一返回占位符，杜绝明文返回。
     */
    public static String maskPhone(String phone) {
        if (phone == null) {
            return null;
        }
        if (!PhoneConstants.isValid(phone)) {
            return PhoneConstants.PHONE_PLACEHOLDER;
        }
        return phone.substring(0, PhoneConstants.PREFIX_LENGTH)
                + PhoneConstants.PHONE_MASK
                + phone.substring(phone.length() - PhoneConstants.SUFFIX_LENGTH);
    }
}
