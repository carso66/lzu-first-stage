package com.xingyun.training.product.application.ability;

import com.xingyun.training.product.application.security.UserContext;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.LoginUser;
import com.xingyun.training.product.domain.ability.user.UserAbility;
import org.springframework.stereotype.Component;

/** 目前只有一个用户服务实现。所有卖家写操作统一从登录上下文取身份。 */
@Component
public class UserAbilityProvider {

    private final UserAbility userAbility;

    public UserAbilityProvider(UserAbility userAbility) {
        this.userAbility = userAbility;
    }

    /** 校验账号与卖家档案归属，返回卖家档案 ID。 */
    public Long requireEnabledSeller() {
        LoginUser user = UserContext.get();
        if (user == null || user.getAccountId() == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        if (!"SELLER".equals(user.getRole()) || user.getUserId() == null) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
        userAbility.checkSellerEnabled(user.getAccountId());
        return user.getUserId();
    }
}
