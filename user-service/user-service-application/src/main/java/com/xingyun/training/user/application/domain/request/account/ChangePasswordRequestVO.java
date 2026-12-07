package com.xingyun.training.user.application.domain.request.account;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * <p> @description 修改密码请求 VO。
 *
 * @author : 训练项目组
 * @date : 2026-11-29
 **/
@Schema(description = "修改密码请求")
@Data
public class ChangePasswordRequestVO {
    /** 原密码 */
    @Schema(description = "原密码", example = "123456")
    @NotBlank(message = "原密码不能为空")
    private String oldPassword;

    /** 新密码 */
    @Schema(description = "新密码", example = "654321")
    @NotBlank(message = "新密码不能为空")
    private String newPassword;
}
