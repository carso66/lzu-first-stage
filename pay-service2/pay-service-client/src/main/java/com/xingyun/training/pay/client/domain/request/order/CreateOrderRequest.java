package com.xingyun.training.pay.client.domain.request.order;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * <p> @description 提交购买清单的下单请求。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
@Data
public class CreateOrderRequest {
    /** 购买明细，至少一项且每一项均须通过校验 */
    @NotEmpty(message = "至少一个商品")
    private List<@NotNull(message = "明细不能为空") @Valid OrderItemRequest> items;
}
