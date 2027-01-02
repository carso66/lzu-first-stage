package com.xingyun.training.pay.application.domain.request.order;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

/**
 * <p> @description 创建订单请求 VO。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Data
public class CreateOrderRequestVO {
    @Valid
    @NotEmpty(message = "至少一个商品")
    private List<OrderItemRequestVO> items;
}
