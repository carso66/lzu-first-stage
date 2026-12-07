package com.xingyun.training.user.application.domain.request.buyer;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * <p> @description 买家启停请求 VO。
 *
 * @author : 训练项目组
 * @date : 2026-11-29
 **/
@Schema(description = "买家启停请求")
@Data
public class UpdateBuyerStatusRequestVO {
    /** 状态 */
    @Schema(description = "买家状态（1 启用 / 0 禁用）", example = "1")
    @NotNull(message = "状态不能为空")
    private Integer status;
}
