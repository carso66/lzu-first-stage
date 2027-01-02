package com.xingyun.training.pay.application.domain.request.order;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * <p> @description 订单明细请求 VO。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Data
public class OrderItemRequestVO {
    @NotNull(message = "skuId 不能为空")
    private Long skuId;
    @NotNull(message = "数量不能为空")
    @Min(value = 1, message = "数量至少 1")
    private Integer quantity;
}
