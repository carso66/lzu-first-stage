package com.xingyun.training.pay.infrastructure.db.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * order_item 单表持久化对象，保存成交快照及原始库存扣减编号。
 *
 * @author 郭子杰
 * @date 2026-12-25
 */
@Data
@TableName("order_item")
public class OrderItemPO {

    /** 数据库自增主键。 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 归属业务订单号，由保存聚合的仓储填入。 */
    private String orderNo;

    /** 规格编号。 */
    private Long skuId;

    /** 成交时商品名称快照。 */
    private String productName;

    /** 成交单价，单位分。 */
    private Long price;

    /** 购买数量。 */
    private Integer quantity;

    /** 明细小计，单位分。 */
    private Long amount;

    /** 稳定扣减编号；历史无编号记录允许为空，不能猜测生成原始编号。 */
    private String deductRequestId;

    /** 创建时间，毫秒。 */
    private Long createdAt;

    /** 更新时间，毫秒。 */
    private Long updatedAt;

    /** 数据版本号。 */
    private Integer version;
}
