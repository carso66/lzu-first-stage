package com.xingyun.training.product.application.security;

import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.common.model.LoginUser;

/**
 * <p> @description 卖家角色守卫：仅校验当前登录用户 role==SELLER，不校验卖家表启用状态。
 *
 * @author : 训练项目组
 * @date : 2026-12-24
 **/
public final class SellerRoleGuard {

    private static final String ROLE_SELLER = "SELLER";

    private SellerRoleGuard() {
    }

    /**
     * 断言当前登录用户是卖家，否则抛出 FORBIDDEN(403)。
     */
    public static void assertSeller() {
        LoginUser loginUser = UserContext.get();
        if (loginUser == null || !ROLE_SELLER.equals(loginUser.getRole())) {
            throw new BizException(ProductServiceErrorCode.FORBIDDEN);
        }
    }
}
