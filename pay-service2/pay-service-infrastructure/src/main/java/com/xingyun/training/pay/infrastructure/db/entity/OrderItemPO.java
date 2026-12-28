package com.xingyun.training.pay.infrastructure.db.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * <p> @description OrderItem 持久化对象，对应表 order_item。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
@Data
@TableName("order_item")
public class OrderItemPO {

    /** 自增主键 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 所属订单号，由订单仓储写入 */
    private String orderNo;
    /** 规格 ID */
    private Long skuId;
    /** 成交时商品名称快照 */
    private String productName;
    /** 成交单价，单位分 */
    private Long price;
    /** 购买数量 */
    private Integer quantity;
    /** 明细小计，单位分 */
    private Long amount;
    /** 创建时间，毫秒 */
    private Long createdAt;
    /** 更新时间，毫秒 */
    private Long updatedAt;
    /** 版本号 */
    private Integer version;
}
