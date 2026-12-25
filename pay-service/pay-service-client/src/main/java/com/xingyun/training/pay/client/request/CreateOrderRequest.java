package com.xingyun.training.pay.client.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * <p> @description 请求参数。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Data
public class CreateOrderRequest {
    /** 要购买的 SKU 与数量。 */
    @NotEmpty(message = "至少一个商品")
    // W3 本轮第 2 步拒绝列表中的空元素，并逐项校验 SKU ID 和数量。
    private List<@NotNull(message = "订单明细不能为空") @Valid OrderItemRequest> items;
}
