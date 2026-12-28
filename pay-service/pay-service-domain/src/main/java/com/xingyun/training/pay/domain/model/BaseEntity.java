package com.xingyun.training.pay.domain.model;

import lombok.Data;

/**
 * 领域对象公共字段；时间统一使用毫秒时间戳。
 *
 * @author 郭子杰
 * @date 2026-12-24
 */
@Data
public abstract class BaseEntity {

    /** 新增记录的初始版本号。 */
    public static final int INITIAL_VERSION = 0;

    /** 数据库主键，与业务订单号、支付单号分开。 */
    private Long id;

    /** 创建时间，毫秒。 */
    private Long createdAt;

    /** 最近更新时间，毫秒。 */
    private Long updatedAt;

    /** 数据版本号，新增时由持久化流程设置。 */
    private Integer version;
}
