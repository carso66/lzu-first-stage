package com.xingyun.training.user.client.domain.request.account;

import com.xingyun.training.user.common.domain.constants.PhoneConstants;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * <p> @description 创建账号请求。
 *
 * @author : 训练项目组
 * @date : 2026-11-29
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
    @NotBlank(message = "手机号不能为空")
    @Pattern(regexp = PhoneConstants.PHONE_PATTERN, message = "手机号格式错误")
    private String phone;

    /** 角色：BUYER / SELLER */
    @NotBlank(message = "角色不能为空")
    private String role;
}
