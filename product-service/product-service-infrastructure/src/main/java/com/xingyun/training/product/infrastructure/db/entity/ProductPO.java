package com.xingyun.training.product.infrastructure.db.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * <p> @description 商品持久化对象，对应表 product。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Data
@TableName("product")
public class ProductPO {

    /** 主键，自增 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 商品名 */
    private String name;
    /** 所属类目 id */
    private Long categoryId;
    /** 状态码：DRAFT / ON / OFF */
    private String status;
    /** 属性值 JSON（属性名 -> 属性值） */
    private String attributes;
    /** 创建时间（毫秒） */
    private Long createdAt;
    /** 更新时间（毫秒） */
    private Long updatedAt;
    /** 版本号 */
    private Integer version;
}
