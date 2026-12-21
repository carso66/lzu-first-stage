package com.xingyun.training.product.application.security;

import com.xingyun.training.product.application.ability.UserAbilityProvider;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.LoginUser;
import com.xingyun.training.product.domain.ability.user.SellerIdentity;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * 将已验证登录账号解析为当前有效卖家，供发布及后续上下架用例复用。
 * 不从请求读取 sellerId，不用 userId 猜归属，不缓存成功身份。
 *
 * @author 训练项目组
 * @date 2026-12-21
 */
@Component
public class CurrentSellerResolver {
    /** Token 角色只作为第一道门，不替代用户域实时状态检查。 */
    private final LoginAccessChecker loginAccessChecker;
    /** 选择已审阅的真实用户能力实现，不直接依赖 Feign 或上游 Response。 */
    private final UserAbilityProvider userAbilityProvider;

    /** 构造注入应用访问检查和领域能力选择器。 */
    public CurrentSellerResolver(LoginAccessChecker loginAccessChecker, UserAbilityProvider userAbilityProvider) {
        this.loginAccessChecker = loginAccessChecker;
        this.userAbilityProvider = userAbilityProvider;
    }

    /**
     * 每次都按可信 accountId 远程确认；正常 401/403 原样传播，无法确认身份报 503。
     * 缺失/非法账号的上下文不能拿 userId 顶替，按未认证拒绝。
     */
    public SellerIdentity requireEffectiveSeller() {
        loginAccessChecker.requireSeller();
        LoginUser login = UserContext.get();
        Long accountId = login.getAccountId();
        if (accountId == null || accountId <= 0) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        SellerIdentity seller = userAbilityProvider.getDefault().currentSeller(accountId);
        // 适配层已严格校验；此处仍不接受替换实现返回的 null 或其他账号身份而继续写库。
        if (seller == null || !Objects.equals(accountId, seller.getAccountId())) {
            throw new BizException(ErrorCode.USER_SERVICE_UNAVAILABLE);
        }
        return seller;
    }
}
