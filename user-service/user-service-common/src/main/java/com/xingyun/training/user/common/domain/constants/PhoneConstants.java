package com.xingyun.training.user.common.domain.constants;

import java.util.regex.Pattern;

/**
 * <p> @description 手机号相关常量：格式规则与脱敏规则。
 *
 * @author : 训练项目组
 * @date : 2026-12-20
 **/
public final class PhoneConstants {

    /** 大陆手机号正则：11 位、1[3-9] 开头 */
    public static final String PHONE_PATTERN = "^1[3-9]\\d{9}$";
    /** 合法手机号脱敏掩码 */
    public static final String PHONE_MASK = "****";
    /** 非法或历史脏号统一占位符 */
    public static final String PHONE_PLACEHOLDER = "***";
    /** 脱敏保留前缀长度 */
    public static final int PREFIX_LENGTH = 3;
    /** 脱敏保留后缀长度 */
    public static final int SUFFIX_LENGTH = 4;

    /** 预编译的手机号正则，避免脱敏热路径重复编译 */
    private static final Pattern PHONE_PATTERN_COMPILED = Pattern.compile(PHONE_PATTERN);

    private PhoneConstants() {
    }

    /**
     * 判断是否为合法大陆手机号（11 位、1[3-9] 开头）。
     */
    public static boolean isValid(String phone) {
        return phone != null && PHONE_PATTERN_COMPILED.matcher(phone).matches();
    }
}
