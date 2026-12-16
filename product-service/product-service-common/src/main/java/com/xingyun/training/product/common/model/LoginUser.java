package com.xingyun.training.product.common.model;

import com.xingyun.training.product.common.enums.user.UserTypeEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * <p> @description 登录用户：token 中的用户信息。
 * <p> 身份类型 role 使用 product-common 的 {@link UserTypeEnum}，
 * 取值与 user-service common 提供的 UserTypeEnum 保持一致；
 * 本地重新声明是为了避免 product Application 层直接依赖 user-service 包（DDD 依赖方向）。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoginUser {
    private Long accountId;
    /** 身份 id：role=SELLER 时为卖家 id，role=BUYER 时为买家 id */
    private Long identityId;
    /** 身份类型：买家 / 卖家，枚举见 {@link UserTypeEnum} */
    private UserTypeEnum role;
    private String name;
}
