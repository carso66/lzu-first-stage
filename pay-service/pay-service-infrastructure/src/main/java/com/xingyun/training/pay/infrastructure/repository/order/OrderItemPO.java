package com.xingyun.training.pay.infrastructure.repository.order;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * order_item 表持久化对象（PO）。
 *
 * <p>保存下单时的商品快照；订单明细只读，不回查商品域。
 * productName 已按 DDL 为 NOT NULL；金额单位统一为分（Long）。
 */
@Data
@TableName("order_item")
public class OrderItemPO {
    /** 自增主键。 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 所属订单编号。 */
    private String orderNo;
    /** SKU 编号（快照）。 */
    private Long skuId;
    /** 商品名称（快照，非空）。 */
    private String productName;
    /** 下单时单价（分，快照）。 */
    private Long price;
    /** 购买数量。 */
    private Integer quantity;
    /** 明细金额（分）。 */
    private Long amount;
    /** 创建时间（epoch 毫秒）。 */
    private Long createdAt;
    /** 最近更新时间（epoch 毫秒）。 */
    private Long updatedAt;
    /** 版本号：初始为 0，当前无明细更新入口，保留列。 */
    private Integer version;
}
