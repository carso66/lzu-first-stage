package com.xingyun.training.pay.client.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 创建订单的单个商品明细请求。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Data
public class OrderItemRequest {
    /** 商品 SKU 编号，必填；服务端据此查询商品域、生成名称快照并校验可售；库存是否足够以扣减结果为准。 */
    @NotNull(message = "skuId 不能为空")
    private Long skuId;

    /** 购买数量，必填，最少 1（整数）。 */
    @NotNull(message = "数量不能为空")
    @Min(value = 1, message = "数量至少 1")
    private Integer quantity;
}
