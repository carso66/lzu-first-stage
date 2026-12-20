package com.xingyun.training.product.domain.aggregate.product.valueobject;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** 零 Spring/数据库的价格规则测试：精确整数分、边界、错误码和值相等语义。 */
class PriceTest {
    /** 不做浮点计算或单位换算，零价和 Long 最大值都按原值保留。 */
    @ParameterizedTest
    @ValueSource(longs = {0L, 1L, 9900L, 9007199254740993L, Long.MAX_VALUE})
    void keepsNonNegativeCentsExactly(long cents) {
        Price price = Price.of(cents);
        assertEquals(Long.valueOf(cents), price.getValue());
    }

    /** null 不能被默认成免费，构造时必须明确拒绝。 */
    @Test
    void rejectsNullInsteadOfDefaultingToZero() {
        BizException exception = assertThrows(BizException.class, () -> Price.of(null));
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), exception.getCode());
    }

    /** 覆盖普通负值和最小 Long，不能通过取绝对值或截断掩盖非法输入。 */
    @ParameterizedTest
    @ValueSource(longs = {-1L, Long.MIN_VALUE})
    void rejectsNegativeCents(long cents) {
        BizException exception = assertThrows(BizException.class, () -> Price.of(cents));
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), exception.getCode());
    }

    /** 值对象按金额比较，而不是按内存地址或实体 id；集合去重遵守相同 hashCode。 */
    @Test
    void comparesByValueRatherThanIdentity() {
        Price first = Price.of(9900L);
        Price sameValue = Price.of(9900L);
        Price different = Price.of(10000L);
        assertNotSame(first, sameValue);
        assertEquals(first, sameValue);
        assertEquals(sameValue, first);
        assertEquals(first.hashCode(), sameValue.hashCode());
        assertNotEquals(first, different);
        assertNotEquals(first, null);
        assertNotEquals(first, 9900L);
        assertEquals(2, new HashSet<>(List.of(first, sameValue, different)).size());
    }
}
