package com.xingyun.training.pay.application.domain.response.order;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 订单详情 / 下单结果的 HTTP 响应 VO。
 */
@Data
@Schema(description = "订单详情")
public class OrderResponseVO {

    /** 订单号，全局唯一。 */
    @Schema(description = "订单号，全局唯一")
    private String orderNo;

    /** 所属买家编号，由登录态对应的买家档案确定。 */
    @Schema(description = "所属买家编号")
    private Long buyerId;

    /** 订单状态：CREATED、PAID 或（选修）CANCELLED。 */
    @Schema(description = "订单状态", allowableValues = {"CREATED", "PAID", "CANCELLED"})
    private String status;

    /** 订单总额，单位：分。 */
    @Schema(description = "订单总额，单位：分")
    private Long amount;

    /** 下单时生成的商品明细快照。 */
    @Schema(description = "商品明细快照列表")
    private List<OrderItemResponseVO> items;

    /** 创建时间，epoch 毫秒。 */
    @Schema(description = "创建时间，epoch 毫秒")
    private Long createdAt;
}
