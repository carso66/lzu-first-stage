package com.xingyun.training.user.application.domain.response.account;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * <p> @description 登录响应 VO。
 *
 * @author : 李松岩
 * @date : 2026-12-24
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
    /** 当前角色的档案 ID，买家为 buyerId，卖家为 sellerId。 */
    @Schema(description = "角色档案 ID（BUYER 为 buyerId，SELLER 为 sellerId）", example = "23")
    private Long userId;
    /** 角色 */
    @Schema(description = "角色（BUYER / SELLER）", example = "BUYER")
    private String role;
    /** 名称 */
    @Schema(description = "用户名称", example = "张三")
    private String name;
}
