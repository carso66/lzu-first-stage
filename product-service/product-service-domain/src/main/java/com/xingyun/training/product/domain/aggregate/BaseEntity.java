package com.xingyun.training.product.domain.aggregate;

import lombok.Data;

/**
 * <p> @description 领域对象基类：id/时间/版本。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Data
public abstract class BaseEntity {

    /** 初始版本号 */
    public static final int INITIAL_VERSION = 0;

    /** 主键 */
    private Long id;
    /** 创建时间（毫秒时间戳） */
    private Long createdAt;
    /** 更新时间（毫秒时间戳） */
    private Long updatedAt;
    /** 版本号 */
    private Integer version;
}
