package com.xingyun.training.pay.common.enums.payment;

import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;

/**
 * 支付状态定义；INIT 可到 SUCCESS 或 FAILED，重复成功回调在用例中幂等处理。
 *
 * @author 郭子杰
 * @date 2026-12-24
 */
public enum PaymentStatusEnum {

    /** 初始化。 */
    INIT,
    /** 支付成功，终态。 */
    SUCCESS,
    /** 支付失败，禁止直接变成 SUCCESS。 */
    FAILED;

    /**
     * 严格解析对外字符串；缺失、空白、大小写错误或未知值均为参数错误。
     * 可选筛选条件应由调用方在非空时再执行解析。
     *
     * @param value 精确枚举名称
     * @return 对应枚举
     */
    public static PaymentStatusEnum from(String value) {
        for (PaymentStatusEnum candidate : values()) {
            if (candidate.name().equals(value)) {
                return candidate;
            }
        }
        throw new BizException(PayServiceErrorCode.PARAM_ERROR);
    }
}
