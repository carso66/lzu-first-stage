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
 * 单元测试：SellerRoleGuard（只验 role==SELLER）。
 */
class SellerRoleGuardTest {

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    @Test
    void assertSellerShouldPassWhenRoleIsSeller() {
        UserContext.set(new LoginUser(1L, 100L, "SELLER", "卖家"));

        assertDoesNotThrow(SellerRoleGuard::assertSeller);
    }

    @Test
    void assertSellerShouldThrowForbiddenWhenRoleIsBuyer() {
        UserContext.set(new LoginUser(1L, 200L, "BUYER", "买家"));

        BizException ex = assertThrows(BizException.class, SellerRoleGuard::assertSeller);

        assertEquals(ProductServiceErrorCode.FORBIDDEN.getCode(), ex.getCode());
    }

    @Test
    void assertSellerShouldThrowForbiddenWhenRoleIsOther() {
        UserContext.set(new LoginUser(1L, 300L, "ADMIN", "管理员"));

        BizException ex = assertThrows(BizException.class, SellerRoleGuard::assertSeller);

        assertEquals(ProductServiceErrorCode.FORBIDDEN.getCode(), ex.getCode());
    }

    @Test
    void assertSellerShouldThrowForbiddenWhenContextMissing() {
        BizException ex = assertThrows(BizException.class, SellerRoleGuard::assertSeller);

        assertEquals(ProductServiceErrorCode.FORBIDDEN.getCode(), ex.getCode());
    }
}
