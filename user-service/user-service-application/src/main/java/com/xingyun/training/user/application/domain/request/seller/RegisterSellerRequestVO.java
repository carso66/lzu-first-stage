package com.xingyun.training.user.application.domain.request.seller;

import com.xingyun.training.user.common.domain.constants.PhoneConstants;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * <p> @description 注册卖家请求 VO。
 *
 * @author : 训练项目组
 * @date : 2026-11-29
 **/
@Schema(description = "注册卖家请求")
@Data
public class RegisterSellerRequestVO {
    /** 登录账号 */
    @Schema(description = "登录账号（全局唯一）", example = "seller01")
    @NotBlank(message = "账号不能为空")
    private String account;

    /** 明文密码 */
    @Schema(description = "登录密码", example = "123456")
    @NotBlank(message = "密码不能为空")
    private String password;

    /** 名称 */
    @Schema(description = "卖家姓名", example = "李四")
    @NotBlank(message = "姓名不能为空")
    private String name;

    /** 手机号 */
    @Schema(description = "手机号（全局唯一）", example = "13800000002")
    @NotBlank(message = "手机号不能为空")
    @Pattern(regexp = PhoneConstants.PHONE_PATTERN, message = "手机号格式错误")
    private String phone;

    /** 店铺名 */
    @Schema(description = "店铺名称", example = "兰州优选旗舰店")
    @NotBlank(message = "店铺名不能为空")
    private String shopName;
}
