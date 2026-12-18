package com.xingyun.training.user.domain.aggregate;

import lombok.Data;

/**
 * <p> @description 领域对象基类：id/时间/版本。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Data
public abstract class BaseEntity {   // 公共基类（存放所有实体供有的字段）

    /** 初始版本号 */
    public static final int INITIAL_VERSION = 0;

    /** 主键 */
    private Long id;
    /** 创建时间（毫秒） */
    private Long createdAt;
    /** 更新时间（毫秒） */
    private Long updatedAt;
    /** 版本号 */
    private Integer version;  // 乐观锁：假设并发冲突很少发生，所以不提前加锁，而是在更新时候检查数据有没有被别人改过
}
