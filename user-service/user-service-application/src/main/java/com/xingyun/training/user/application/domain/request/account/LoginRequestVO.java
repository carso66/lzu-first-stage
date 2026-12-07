package com.xingyun.training.user.application.domain.request.account;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * <p> @description 登录请求 VO。
 *
 * @author : 训练项目组
 * @date : 2026-11-29
 **/
@Schema(description = "密码登录请求")
@Data
public class LoginRequestVO {
    /** 登录账号 */
    @Schema(description = "登录账号", example = "buyer01")
    @NotBlank(message = "账号不能为空")
    private String account;

    /** 明文密码 */
    @Schema(description = "登录密码", example = "123456")
    @NotBlank(message = "密码不能为空")
    private String password;
}
