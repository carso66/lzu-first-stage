package com.xingyun.training.product.infrastructure.db.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * <p> @description 类目持久化对象，对应表 category。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Data
@TableName("category")
public class CategoryPO {

    /** 主键，自增 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 父类目 id，顶级为 0 */
    private Long parentId;
    /** 类目名 */
    private String name;
    /** 层级，顶级 1 */
    private Integer level;
    /** 同级排序 */
    private Integer sort;
    /** 状态码：1 启用 / 0 禁用 */
    private Integer status;
    /** 创建时间（毫秒） */
    private Long createdAt;
    /** 更新时间（毫秒） */
    private Long updatedAt;
    /** 版本号 */
    private Integer version;
}
