package com.xingyun.training.product.application.security;

import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.common.model.LoginUser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 单元测试：BuyerRoleGuard（只验 role==BUYER）。
 */
class BuyerRoleGuardTest {

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    @Test
    void assertBuyerShouldPassWhenRoleIsBuyer() {
        UserContext.set(new LoginUser(1L, 200L, "BUYER", "买家"));

        assertDoesNotThrow(BuyerRoleGuard::assertBuyer);
    }

    @Test
    void assertBuyerShouldThrowForbiddenWhenRoleIsSeller() {
        UserContext.set(new LoginUser(1L, 100L, "SELLER", "卖家"));

        BizException ex = assertThrows(BizException.class, BuyerRoleGuard::assertBuyer);

        assertEquals(ProductServiceErrorCode.FORBIDDEN.getCode(), ex.getCode());
    }

    @Test
    void assertBuyerShouldThrowForbiddenWhenRoleIsOther() {
        UserContext.set(new LoginUser(1L, 300L, "ADMIN", "管理员"));

        BizException ex = assertThrows(BizException.class, BuyerRoleGuard::assertBuyer);

        assertEquals(ProductServiceErrorCode.FORBIDDEN.getCode(), ex.getCode());
    }

    @Test
    void assertBuyerShouldThrowForbiddenWhenContextMissing() {
        BizException ex = assertThrows(BizException.class, BuyerRoleGuard::assertBuyer);

        assertEquals(ProductServiceErrorCode.FORBIDDEN.getCode(), ex.getCode());
    }
}
