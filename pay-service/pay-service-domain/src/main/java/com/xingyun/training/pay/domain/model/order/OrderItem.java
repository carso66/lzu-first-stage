package com.xingyun.training.pay.domain.model.order;

import com.xingyun.training.pay.domain.model.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * <p> @description 订单明细实体。
 * <p> W3 本轮第 1 步补充原有字段的说明，明确成交价快照和小计的含义。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Data
@EqualsAndHashCode(callSuper = true)
public class OrderItem extends BaseEntity {
    /** 成交规格 ID */
    private Long skuId;
    /** 下单时的商品名称快照 */
    private String productName;
    /** 下单时的成交单价（分） */
    private Long price;
    /** 购买数量 */
    private Integer quantity;
    /** 明细小计（分），等于成交单价乘以购买数量 */
    private Long amount;
}
