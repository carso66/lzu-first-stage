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
    @TableId(type = IdType.AUTO)
    private Long id;
    private String name;
    private Long categoryId;
    /** 商品状态：DRAFT / ON / OFF。 */
    private String status;
    /** 属性值的 JSON 对象。 */
    private String attributes;
    private Long createdAt;
    private Long updatedAt;
    private Integer version;
}
