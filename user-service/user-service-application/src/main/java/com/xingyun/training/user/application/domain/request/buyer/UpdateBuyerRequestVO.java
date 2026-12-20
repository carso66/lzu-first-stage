package com.xingyun.training.user.application.domain.request.buyer;

import com.xingyun.training.user.common.domain.constants.PhoneConstants;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * <p> @description 修改买家请求 VO。
 *
 * @author : 训练项目组
 * @date : 2026-11-29
 **/
@Schema(description = "修改买家资料请求（仅传入需要修改的字段）")
@Data
public class UpdateBuyerRequestVO {
    /** 名称 */
    @Schema(description = "买家姓名", example = "张三（已修改）")
    private String name;
    /** 手机号 */
    @Schema(description = "手机号", example = "13800000011")
    @Pattern(regexp = PhoneConstants.PHONE_PATTERN, message = "手机号格式错误")
    private String phone;
    /** 合作状态 */
    @Schema(description = "合作状态（1 合作中 / 2 终止）", example = "1")
    private Integer cooperationStatus;
}
