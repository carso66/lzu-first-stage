package com.xingyun.training.product.application.security;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.LoginUser;
import org.springframework.stereotype.Component;

/**
 * 应用层登录访问检查，供需要卖家角色的 Cmd 入口复用。
 * 只检查已验证登录态中的角色，不代表已远程校验账号或卖家档案的实时状态。
 */
@Component
public class LoginAccessChecker {

    /** 与现有登录契约中的 SELLER 角色保持一致，不引入用户域代码依赖。 */
    private static final String SELLER_ROLE = "SELLER";

    /**
     * 只允许登录卖家继续执行；未登录为 401，其他角色（含缺失、未知角色）为 403。
     * 放在 Cmd 开头调用，防止本地调用绕过 Controller 的角色限制。
     */
    public void requireSeller() {
        LoginUser loginUser = UserContext.get();
        if (loginUser == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        if (!SELLER_ROLE.equals(loginUser.getRole())) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
    }
}
