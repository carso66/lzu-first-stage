package com.xingyun.training.product.domain.aggregate.product.valueobject;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** 独立验证库存快照的规则，不把此处通过当成数据库扣减或并发防超卖已完成。 */
class StockTest {
    /** 零库存、一件、一般数量和最大 Integer 都是合法快照，不擅自限制业务上限。 */
    @ParameterizedTest
    @ValueSource(ints = {0, 1, 10, 100000, Integer.MAX_VALUE})
    void keepsNonNegativeQuantityExactly(int quantity) {
        Stock stock = Stock.of(quantity);
        assertEquals(Integer.valueOf(quantity), stock.getValue());
    }

    /** 未提供库存不等于零库存，不能默认补零掩盖缺失数据。 */
    @Test
    void rejectsNullInsteadOfDefaultingToZero() {
        BizException exception = assertThrows(BizException.class, () -> Stock.of(null));
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), exception.getCode());
    }

    /** 普通负数和最小 Integer 均明确拒绝，不自动修正。 */
    @ParameterizedTest
    @ValueSource(ints = {-1, Integer.MIN_VALUE})
    void rejectsNegativeQuantity(int quantity) {
        BizException exception = assertThrows(BizException.class, () -> Stock.of(quantity));
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), exception.getCode());
    }

    /** 相同数量的独立对象值相等，可用于快照对比；并不代表属于同一个 SKU。 */
    @Test
    void comparesByValueRatherThanIdentity() {
        Stock first = Stock.of(10);
        Stock sameValue = Stock.of(10);
        Stock different = Stock.of(11);
        assertNotSame(first, sameValue);
        assertEquals(first, sameValue);
        assertEquals(sameValue, first);
        assertEquals(first.hashCode(), sameValue.hashCode());
        assertNotEquals(first, different);
        assertNotEquals(first, null);
        assertNotEquals(first, 10);
        assertEquals(2, new HashSet<>(List.of(first, sameValue, different)).size());
    }
}
