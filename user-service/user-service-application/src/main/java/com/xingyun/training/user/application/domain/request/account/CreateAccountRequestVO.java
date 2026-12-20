package com.xingyun.training.user.application.domain.request.account;

import com.xingyun.training.user.common.domain.constants.PhoneConstants;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * <p> @description 创建账号请求 VO。
 *
 * @author : 训练项目组
 * @date : 2026-11-29
 **/
@Schema(description = "创建账号请求")
@Data
public class CreateAccountRequestVO {
    /** 登录账号 */
    @Schema(description = "登录账号（全局唯一）", example = "ops01")
    @NotBlank(message = "账号不能为空")
    private String account;

    /** 明文密码 */
    @Schema(description = "登录密码", example = "123456")
    @NotBlank(message = "密码不能为空")
    private String password;

    /** 名称 */
    @Schema(description = "用户名称", example = "王五")
    @NotBlank(message = "名称不能为空")
    private String name;

    /** 手机号 */
    @Schema(description = "手机号（全局唯一）", example = "13800000009")
    @NotBlank(message = "手机号不能为空")
    @Pattern(regexp = PhoneConstants.PHONE_PATTERN, message = "手机号格式错误")
    private String phone;

    /** 角色 */
    @Schema(description = "角色（BUYER / SELLER）", example = "BUYER")
    @NotBlank(message = "角色不能为空")
    private String role;
}
