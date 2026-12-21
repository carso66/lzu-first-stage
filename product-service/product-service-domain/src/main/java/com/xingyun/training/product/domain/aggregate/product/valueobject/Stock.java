package com.xingyun.training.product.domain.aggregate.product.valueobject;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

/** 库存数量值对象：非空、非负的数量快照，不代表库存预占或并发扣减结果。 */
@Getter
@EqualsAndHashCode
@ToString
public final class Stock {
    /** 库存数量，零库存合法，范围与接口 Integer、数据库 INT 保持一致。 */
    private final Integer value;

    /** 工厂检查通过后才构造；无 setter，修改库存需产生新快照或通过仓储条件更新。 */
    private Stock(Integer value) {
        this.value = value;
    }

    /**
     * 构造合法库存快照，null 或负数报 PARAM_ERROR。
     * 不在内存实现“先判断再减库存”，防超卖留给后续数据库原子条件更新。
     */
    public static Stock of(Integer value) {
        if (value == null || value < 0) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        return new Stock(value);
    }
}
