package com.xingyun.training.pay.domain.aggregate.order.valueobject;

import lombok.Data;

/**
 * <p> @description 库存扣减清单项，承载规格 ID 与购买数量。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
@Data
public class StockItem {

    /** 规格 ID，必填 */
    private Long skuId;
    /** 购买数量，必须大于等于 1 */
    private Integer quantity;
}
