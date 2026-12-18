package com.xingyun.training.product.domain.model.product;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import lombok.Value;

/**
 * <p> @description SKU 单价值对象：以「分」为单位的正整数，严禁 double。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Value
public class Price {

    /** 单价，单位为分。 */
    Long cents;

    private Price(Long cents) {
        this.cents = cents;
    }

    /** 根据正整数分构造单价，null 或非正数拒绝。 */
    public static Price of(Long cents) {
        if (cents == null || cents <= 0L) {
            throw new BizException(ErrorCode.PARAM_ERROR, "价格必须为正整数（分）");
        }
        return new Price(cents);
    }

    /** 以已有值还原（允许 0，用于历史数据读取）。 */
    public static Price ofAllowZero(Long cents) {
        if (cents == null || cents < 0L) {
            throw new BizException(ErrorCode.PARAM_ERROR, "价格不能为负");
        }
        return new Price(cents);
    }
}
