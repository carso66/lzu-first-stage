package com.xingyun.training.pay.domain.model.order;

import com.xingyun.training.pay.domain.model.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * <p> @description 订单明细实体（下单时的只读快照）。
 *
 * 不变量：skuId 为正；quantity ≥ 1；price ≥ 0；amount = price × quantity；
 * 快照字段（skuId、productName、price、quantity、amount）创建后永不修改，
 * 查询时绝不回查商品域最新名称/价格。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Data
@EqualsAndHashCode(callSuper = true)
public class OrderItem extends BaseEntity {
    /** 所属订单编号（第 1 步新增字段，骨架没有；持久化 order_item 关联用）。 */
    private String orderNo;
    /** SKU 编号（快照）。 */
    private Long skuId;
    /** 商品名称（快照，必填非空；D02-A 取 ProductResponse.name，不拼接 spec；长度 ≤ 128）。 */
    private String productName;
    /** 下单时单价（分，快照）。 */
    private Long price;
    /** 购买数量（≥ 1）。 */
    private Integer quantity;
    /** 明细金额 = price × quantity（分）。 */
    private Long amount;
}
