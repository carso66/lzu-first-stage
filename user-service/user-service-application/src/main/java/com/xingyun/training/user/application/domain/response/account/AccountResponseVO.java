package com.xingyun.training.user.application.domain.response.account;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * <p> @description 账号响应 VO。
 *
 * @author : 训练项目组
 * @date : 2026-11-29
 **/
@Schema(description = "账号详情响应")
@Data
public class AccountResponseVO {
    /** 账号 id */
    @Schema(description = "账号 ID", example = "1")
    private Long accountId;
    /** 登录账号 */
    @Schema(description = "登录账号", example = "buyer01")
    private String account;
    /** 名称 */
    @Schema(description = "用户名称", example = "张三")
    private String name;
    /** 手机号 */
    @Schema(description = "手机号（已脱敏）", example = "138****0001")
    private String phone;
    /** 状态 */
    @Schema(description = "账号状态（1 启用 / 0 禁用）", example = "1")
    private Integer status;
    /** 角色 */
    @Schema(description = "角色（BUYER / SELLER）", example = "BUYER")
    private String role;
}
