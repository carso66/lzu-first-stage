package com.xingyun.training.pay.common.enums.payment;

import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;

/**
 * 本阶段模拟支付渠道；按 TECH 设计只接受 MOCK，不接真实支付。
 *
 * @author 郭子杰
 * @date 2026-12-24
 */
public enum PaymentChannelEnum {

    /** 课程模拟支付。 */
    MOCK;

    /**
     * 严格解析对外字符串；缺失、空白、大小写错误或未知值均为参数错误。
     * 可选筛选条件应由调用方在非空时再执行解析。
     *
     * @param value 精确枚举名称
     * @return 对应枚举
     */
    public static PaymentChannelEnum from(String value) {
        for (PaymentChannelEnum candidate : values()) {
            if (candidate.name().equals(value)) {
                return candidate;
            }
        }
        throw new BizException(PayServiceErrorCode.PARAM_ERROR);
    }
}
