package com.xingyun.training.pay.common.domain.dto;

import lombok.Data;

/**
 * 订单明细公共数据：对外只暴露成交快照，不暴露内部扣减编号。
 *
 * @author 郭子杰
 * @date 2026-12-24
 */
@Data
public class OrderItemDTO {

    /** 商品规格编号。 */
    private Long skuId;

    /** 成交时商品名称快照。 */
    private String productName;

    /** 成交单价，单位分。 */
    private Long price;

    /** 购买数量。 */
    private Integer quantity;

    /** 本条明细小计，单位分。 */
    private Long amount;
}
