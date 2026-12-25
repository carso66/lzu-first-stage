package com.xingyun.training.pay.infrastructure.db.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * orders 单表持久化对象，不包含订单明细集合。
 *
 * @author 郭子杰
 * @date 2026-12-25
 */
@Data
@TableName("orders")
public class OrderPO {

    /** 数据库自增主键。 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 唯一业务订单号。 */
    private String orderNo;

    /** 买家档案编号，不是账号编号。 */
    private Long buyerId;

    /** 数据库状态名称，转换器负责映射领域枚举。 */
    private String status;

    /** 订单金额，单位分。 */
    private Long amount;

    /** 创建时间，毫秒。 */
    private Long createdAt;

    /** 更新时间，毫秒。 */
    private Long updatedAt;

    /** 数据版本号。 */
    private Integer version;
}
