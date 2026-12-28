package com.xingyun.training.pay.application.domain.request.order;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * <p> @description 下单时提交的购买清单。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
@Data
public class CreateOrderRequestVO {
    /** 购买明细，至少一项且每一项均须通过校验 */
    @NotEmpty(message = "至少一个商品")
    private List<@NotNull(message = "明细不能为空") @Valid OrderItemRequestVO> items;
}
