package com.xingyun.training.pay.infrastructure.repository.order;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * orders 表持久化对象（PO）。
 *
 * <p>只作为数据库行与领域模型之间的载体，不放入业务规则。
 * 数据库用下划线列名，MyBatis-Plus 按驼峰自动映射。
 * status 存 {@code OrderStatus} 枚举名；createdAt/updatedAt 为 epoch 毫秒；
 * version 仅为审计字段，不启用乐观锁拦截器判断。
 */
@Data
@TableName("orders")
public class OrderPO {
    /** 自增主键，不对外暴露；保存后回填到领域对象 id。 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 订单编号（业务唯一键）。 */
    private String orderNo;
    /** 买家编号。 */
    private Long buyerId;
    /** 订单状态枚举名：CREATED / PAID / CANCELLED。 */
    private String status;
    /** 订单总金额（分）。 */
    private Long amount;
    /** 创建时间（epoch 毫秒）。 */
    private Long createdAt;
    /** 最近更新时间（epoch 毫秒）。 */
    private Long updatedAt;
    /** 版本号：初始为 0，状态条件更新时 +1，不参与业务判断。 */
    private Integer version;
}
