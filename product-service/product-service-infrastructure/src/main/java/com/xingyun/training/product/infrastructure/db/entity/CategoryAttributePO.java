package com.xingyun.training.product.infrastructure.db.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * <p> @description 类目-属性关系持久化对象，对应表 category_attribute。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Data
@TableName("category_attribute")
public class CategoryAttributePO {

    /** 主键，自增 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 类目 id */
    private Long categoryId;
    /** 属性 id */
    private Long attributeId;
    /** 该类目下是否必填 */
    private Integer requiredFlag;
    /** 该类目下展示顺序 */
    private Integer sort;
    /** 创建时间（毫秒） */
    private Long createdAt;
    /** 更新时间（毫秒） */
    private Long updatedAt;
    /** 版本号 */
    private Integer version;
}
