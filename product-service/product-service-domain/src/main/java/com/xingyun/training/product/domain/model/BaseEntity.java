package com.xingyun.training.product.domain.model;

import lombok.Data;

/**
 * <p> @description 领域对象基类：id/时间/版本。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Data
public abstract class BaseEntity {
    /** 新记录入库时使用的初始版本。 */
    public static final int INITIAL_VERSION = 0;

    private Long id;
    private Long createdAt;
    private Long updatedAt;
    private Integer version;
}
