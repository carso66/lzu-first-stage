package com.xingyun.training.pay.domain.model;

import lombok.Data;

/**
 * <p> @description 领域对象基类：id/时间/版本。
 * <p> W3 本轮第 1 步补充字段注释，明确原有时间戳使用毫秒。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Data
public abstract class BaseEntity {
    /** W3 本轮第 7 步新增，保存新实体时使用的初始版本号。 */
    public static final int INITIAL_VERSION = 0;

    /** 主键 */
    private Long id;
    /** 创建时间戳（毫秒） */
    private Long createdAt;
    /** 更新时间戳（毫秒） */
    private Long updatedAt;
    /** 版本号 */
    private Integer version;
}
