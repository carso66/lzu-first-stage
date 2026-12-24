package com.xingyun.training.user.application.domain.response.account;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * <p> @description 登录响应 VO。
 *
 * @author : 训练项目组
 * @date : 2026-11-29
 **/
@Schema(description = "登录响应")
@Data
public class LoginResponseVO {
    /** JWT */
    @Schema(description = "JWT Token（复制到右上角 Authorize 使用，无需手写 Bearer 前缀）")
    private String token;
    /** 账号 id */
    @Schema(description = "账号 ID", example = "1")
    private Long accountId;
    /** 卖家使用卖家档案 ID，买家沿用账号 ID。 */
    @Schema(description = "SELLER 对应 sellerId，BUYER 对应 buyerId；仅有账号时为空", example = "1")
    private Long userId;
    /** 角色 */
    @Schema(description = "角色（BUYER / SELLER）", example = "BUYER")
    private String role;
    /** 名称 */
    @Schema(description = "用户名称", example = "张三")
    private String name;
}
