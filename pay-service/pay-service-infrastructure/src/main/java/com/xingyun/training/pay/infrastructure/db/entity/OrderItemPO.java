package com.xingyun.training.pay.infrastructure.db.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 订单明细表的持久化对象。
 * <p>W3 本轮第 5 步新增，对应 {@code order_item}。
 *
 * @author 唐荣君
 * @date 2026-12-25
 */
@Data
@TableName("order_item")
public class OrderItemPO {

    /** 自增主键。 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属订单号，对应 {@code orders.order_no}。 */
    private String orderNo;

    /** 成交的 SKU ID。 */
    private Long skuId;

    /** 下单时保存的商品名称。 */
    private String productName;

    /** 下单时保存的成交单价，单位为分。 */
    private Long price;

    /** 购买数量。 */
    private Integer quantity;

    /** 该明细小计，单位为分。 */
    private Long amount;

    /** 创建时间戳，单位为毫秒。 */
    private Long createdAt;

    /** 更新时间戳，单位为毫秒。 */
    private Long updatedAt;

    /** 版本号。 */
    private Integer version;
}
