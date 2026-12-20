package com.xingyun.training.product.domain.ability.user;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

/** 本域身份结果只验证编号完整性，不将本测试视为远程经营资格校验。 */
class SellerIdentityTest {

    /** 两种主键可以不同，也可以恰好相同，不应建立编号相等的业务假设。 */
    @Test
    void preservesIndependentIdsAndValueEquality() {
        // Arrange / Act：创建值相等但引用不同的身份对象。
        SellerIdentity identity = SellerIdentity.of(10L, 200L);
        SellerIdentity same = SellerIdentity.of(10L, 200L);

        // Assert：精确保留编号，按值比较。
        assertEquals(10L, identity.getAccountId());
        assertEquals(200L, identity.getSellerId());
        assertNotSame(identity, same);
        assertEquals(identity, same);
        assertEquals(identity.hashCode(), same.hashCode());
        assertNotEquals(identity, SellerIdentity.of(10L, 201L));
        assertDoesNotThrow(() -> SellerIdentity.of(10L, 10L));
        assertDoesNotThrow(() -> SellerIdentity.of(Long.MAX_VALUE, Long.MAX_VALUE));
    }

    /** 账号编号非空且为正数；0 不是顶级类目，不沿用其他聚合的编号规则。 */
    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {0L, -1L})
    void rejectsInvalidAccountId(Long id) {
        // Arrange / Act：卖家编号合法，只破坏账号编号。
        BizException failure = assertThrows(BizException.class, () -> SellerIdentity.of(id, 200L));
        // Assert：直接构造的非法参数使用本域参数错误。
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), failure.getCode());
    }

    /** 卖家编号同样必须完整，不能自动回退为账号编号。 */
    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {0L, -1L})
    void rejectsInvalidSellerId(Long id) {
        // Arrange / Act：账号合法，只破坏卖家编号。
        BizException failure = assertThrows(BizException.class, () -> SellerIdentity.of(10L, id));
        // Assert：不虚构默认卖家身份。
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), failure.getCode());
    }
}
