package com.xingyun.training.pay.client.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 创建订单请求。
 *
 * <p>只接收商品与数量；商品名、单价和订单总额均由服务端生成。请求中不存在价格/总额字段，
 * 即使额外传入也不会被读取。</p>
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Data
public class CreateOrderRequest {
    /**
     * 订单项列表，至少一个；通过 {@code @Valid} 逐元素级联校验 {@link OrderItemRequest}
     * 内部的 skuId/quantity 约束，并拒绝 null 元素。
     */
    @Valid
    @NotEmpty(message = "至少一个商品")
    private List<@NotNull(message = "订单项不能为空") OrderItemRequest> items;
}
