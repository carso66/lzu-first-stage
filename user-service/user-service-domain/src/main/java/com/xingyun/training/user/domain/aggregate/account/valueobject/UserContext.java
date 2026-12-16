package com.xingyun.training.user.domain.aggregate.account.valueobject;

import com.xingyun.training.user.common.enums.account.UserTypeEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * <p> @description 登录用户：token 中的用户信息。
 * <p> 身份类型使用 user-service-common 提供的 {@link UserTypeEnum}。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserContext {
    /** 账号 id */
    private Long accountId;
    /** 身份 id：role=BUYER 时为买家 id，role=SELLER 时为卖家 id */
    private Long identityId;
    /** 身份类型：BUYER / SELLER，枚举见 {@link UserTypeEnum} */
    private UserTypeEnum role;
    /** 账号名称 */
    private String name;
}
