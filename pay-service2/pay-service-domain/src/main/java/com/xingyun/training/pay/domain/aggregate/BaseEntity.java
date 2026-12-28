package com.xingyun.training.pay.domain.aggregate;

import lombok.Data;

/**
 * <p> @description 领域对象基类，承载主键、毫秒时间戳和版本号。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
@Data
public abstract class BaseEntity {

    /** 初始版本号 */
    public static final int INITIAL_VERSION = 0;

    /** 自增主键 */
    private Long id;
    /** 创建时间，毫秒 */
    private Long createdAt;
    /** 更新时间，毫秒 */
    private Long updatedAt;
    /** 版本号 */
    private Integer version;
}
