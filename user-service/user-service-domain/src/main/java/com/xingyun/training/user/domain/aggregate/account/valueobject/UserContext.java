package com.xingyun.training.user.domain.aggregate.account.valueobject;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * <p> @description 登录用户：token 中的用户信息。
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
    /** SELLER 对应 sellerId，BUYER 对应 buyerId；仅有账号时为空。 */
    private Long userId;
    /** BUYER / SELLER */
    private String role;
    /** 账号名称 */
    private String name;
}
