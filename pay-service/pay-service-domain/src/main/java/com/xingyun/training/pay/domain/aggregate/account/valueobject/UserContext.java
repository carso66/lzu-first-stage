package com.xingyun.training.pay.domain.aggregate.account.valueobject;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * <p> @description 登录用户：token 中的用户信息。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserContext {
    /** 登录账号 ID */
    private Long accountId;
    /** Token 中的业务身份 ID */
    private Long userId;
    /** 登录角色 */
    private String role;
    /** 登录名称 */
    private String name;
}
