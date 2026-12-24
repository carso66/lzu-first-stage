package com.xingyun.training.pay.application.domain.request.order;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 创建订单的 HTTP 请求 VO。
 *
 * <p>字段与 client 契约一致：items 至少一个，并对每个明细做级联校验；
 * 客户端传入的价格、总额等字段不会被读取。</p>
 */
@Data
@Schema(description = "创建订单请求")
public class CreateOrderRequestVO {

    /**
     * 订单项列表，至少一个；@Valid 会继续校验每个非空明细的 skuId/quantity。
     */
    @Valid
    @NotEmpty(message = "至少一个商品")
    @Schema(description = "订单项列表，至少一个")
    private List<@NotNull(message = "订单项不能为空") OrderItemRequestVO> items;
}
