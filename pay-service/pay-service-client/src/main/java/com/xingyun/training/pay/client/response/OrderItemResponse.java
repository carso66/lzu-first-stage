package com.xingyun.training.pay.client.response;

import lombok.Data;

/**
 * 订单商品项快照（下单时由服务端生成，之后只读不改）。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Data
public class OrderItemResponse {
    /** 商品 SKU 编号。 */
    private Long skuId;

    /** 下单时的商品名称快照（来自商品域详情接口的 name）。 */
    private String productName;

    /** 下单时的商品单价快照，单位：分。 */
    private Long price;

    /** 购买数量。 */
    private Integer quantity;

    /** 该明细小计 = price × quantity，单位：分。 */
    private Long amount;
}
