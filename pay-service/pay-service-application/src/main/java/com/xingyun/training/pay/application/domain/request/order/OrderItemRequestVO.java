package com.xingyun.training.pay.application.domain.request.order;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 创建订单的单个商品明细请求 VO。
 *
 * <p>只接收 SKU 与购买数量；商品名称、单价和订单总额都由服务端生成。</p>
 */
@Data
@Schema(description = "创建订单的单个商品明细，只接收 SKU 与数量")
public class OrderItemRequestVO {

    /** 商品 SKU 编号，必填；服务端按此查询商品域并生成快照。 */
    @NotNull(message = "skuId 不能为空")
    @Schema(description = "商品 SKU 编号", example = "1")
    private Long skuId;

    /** 购买数量，必填，最少 1。 */
    @NotNull(message = "数量不能为空")
    @Min(value = 1, message = "数量至少 1")
    @Schema(description = "购买数量，最少 1", example = "1")
    private Integer quantity;
}
