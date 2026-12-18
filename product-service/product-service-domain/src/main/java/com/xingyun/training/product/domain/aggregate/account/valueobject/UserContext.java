package com.xingyun.training.product.domain.aggregate.account.valueobject;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * <p> @description 登录用户：token 中的用户信息。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserContext {
    /** 账号 id */
    private Long accountId;
    /** 登录凭证中的用户 ID */
    private Long userId;
    /** BUYER / SELLER */
    private String role;
    /** 账号名称 */
    private String name;
}
