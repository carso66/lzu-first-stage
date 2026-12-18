package com.xingyun.training.product.domain.aggregate;

import lombok.Data;

/**
 * <p> @description 领域对象基类：id/时间/版本。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Data
public abstract class BaseEntity {
    private Long id;
    private Long createdAt;
    private Long updatedAt;
    private Integer version;
}