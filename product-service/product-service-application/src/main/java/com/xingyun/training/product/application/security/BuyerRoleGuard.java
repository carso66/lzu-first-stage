package com.xingyun.training.product.application.security;

import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.common.model.LoginUser;

/**
 * <p> @description 买家角色守卫：仅校验当前登录用户 role==BUYER。
 *
 * @author : 训练项目组
 * @date : 2026-12-24
 **/
public final class BuyerRoleGuard {

    private static final String ROLE_BUYER = "BUYER";

    private BuyerRoleGuard() {
    }

    /**
     * 断言当前登录用户是买家，否则抛出 FORBIDDEN(403)。
     */
    public static void assertBuyer() {
        LoginUser loginUser = UserContext.get();
        if (loginUser == null || !ROLE_BUYER.equals(loginUser.getRole())) {
            throw new BizException(ProductServiceErrorCode.FORBIDDEN);
        }
    }
}
