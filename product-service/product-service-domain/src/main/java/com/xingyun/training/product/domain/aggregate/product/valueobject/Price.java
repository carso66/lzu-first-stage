package com.xingyun.training.product.domain.aggregate.product.valueobject;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

/** 商品价格值对象：整数分、非空、非负；不负责折扣、金额运算或数据库读写。 */
@Getter
@EqualsAndHashCode
@ToString
public final class Price {
    /** 金额，单位为分；零价合法，范围与接口 Long、数据库 BIGINT 保持一致。 */
    private final Long value;

    /** 只由工厂在校验后构造，不提供无参构造和 setter，避免产生或修改成非法价格。 */
    private Price(Long value) {
        this.value = value;
    }

    /**
     * 根据整数分构造合法价格，null 或负数报 PARAM_ERROR。
     * 不提供 double/元转换入口，HTTP 小数与溢出由后续入口绑定负责拒绝。
     */
    public static Price of(Long value) {
        if (value == null || value < 0) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        return new Price(value);
    }
}
