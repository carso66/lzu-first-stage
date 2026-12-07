package com.xingyun.training.user.application.domain.request.account;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * <p> @description 发送短信验证码请求 VO。
 *
 * @author : 训练项目组
 * @date : 2026-11-29
 **/
@Schema(description = "发送短信验证码请求")
@Data
public class SmsCodeRequestVO {
    /** 手机号 */
    @Schema(description = "接收验证码的手机号", example = "13800000001")
    @NotBlank(message = "手机号不能为空")
    private String phone;
}
