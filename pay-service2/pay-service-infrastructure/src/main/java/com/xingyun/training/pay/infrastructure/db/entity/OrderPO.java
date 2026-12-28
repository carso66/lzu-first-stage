package com.xingyun.training.pay.infrastructure.db.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * <p> @description Order 持久化对象，对应表 orders。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
@Data
@TableName("orders")
public class OrderPO {

    /** 自增主键 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 业务订单号 */
    private String orderNo;
    /** 归属账号 ID */
    private Long accountId;
    /** 真实买家 ID */
    private Long buyerId;
    /** 订单状态编码 */
    private String status;
    /** 订单总金额，单位分 */
    private Long amount;
    /** 库存回补状态编码 */
    private String stockRestoreStatus;
    /** 创建时间，毫秒 */
    private Long createdAt;
    /** 更新时间，毫秒 */
    private Long updatedAt;
    /** 版本号 */
    private Integer version;
}
