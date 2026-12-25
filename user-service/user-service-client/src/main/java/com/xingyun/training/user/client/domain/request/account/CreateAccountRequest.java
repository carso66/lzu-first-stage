package com.xingyun.training.user.client.domain.request.account;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * <p> @description 创建账号请求。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
@Data
public class CreateAccountRequest {
    /** 登录账号，全局唯一 */
    @NotBlank(message = "账号不能为空")
    private String account;

    /** 明文密码，服务端 BCrypt 后入库 */
    @NotBlank(message = "密码不能为空")
    private String password;

    /** 账号名称 */
    @NotBlank(message = "名称不能为空")
    private String name;

    /** 手机号 */
    private String phone;

    /** 角色：BUYER / SELLER */
    @NotBlank(message = "角色不能为空")
    private String role;

    /** 卖家店铺名称，创建卖家账号时必填。 */
    private String shopName;
}
