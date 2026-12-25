package com.xingyun.training.pay.application.domain.request.order;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * <p> @description 购买清单中的商品规格和购买数量。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
@Data
public class OrderItemRequestVO {
    /** 商品规格 ID */
    @NotNull(message = "skuId 不能为空")
    private Long skuId;
    /** 购买数量，至少一件 */
    @NotNull(message = "数量不能为空")
    @Min(value = 1, message = "数量至少 1")
    private Integer quantity;
}
