package com.xingyun.training.product.application.domain.request.product;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 内部扣库存HTTP请求，与client Request隔离；不提供卖家或商品归属入参。
 *
 * @author 训练项目组
 * @date 2026-12-21
 */
@Data
@Schema(description = "SKU扣库存参数")
public class StockDeductRequestVO {
    /** 非空正整数，不允许小数截断；余量由数据库条件更新判断。 */
    @NotNull(message = "数量不能为空")
    @Min(value = 1, message = "数量至少 1")
    @Schema(description = "本次扣减数量，必须为正整数；重复请求会再次扣减", example = "1", minimum = "1")
    private Integer quantity;
}
