package com.xingyun.training.user.application.domain.response.account;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * <p> @description 短信验证码响应 VO。
 *
 * @author : 训练项目组
 * @date : 2026-11-29
 **/
@Schema(description = "短信验证码响应")
@Data
public class SmsCodeResponseVO {
    /** 验证码 */
    @Schema(description = "短信验证码（降级默认值 123456）", example = "123456")
    private String code;
}
