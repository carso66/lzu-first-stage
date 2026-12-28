package com.xingyun.training.pay.client.domain.request.order;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

/**
 * 下单明细输入，只接收规格编号和数量。
 *
 * @author 郭子杰
 * @date 2026-12-24
 */
@Data
public class OrderItemRequest {

    /** 商品规格编号，必须为正数。 */
    @NotNull(message = "skuId 不能为空")
    @Positive(message = "skuId 必须大于 0")
    private Long skuId;

    /** 购买数量，必须为正整数。 */
    @NotNull(message = "数量不能为空")
    @Positive(message = "数量必须大于 0")
    private Integer quantity;
}
