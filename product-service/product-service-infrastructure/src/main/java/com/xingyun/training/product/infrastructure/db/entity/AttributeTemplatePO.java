package com.xingyun.training.product.infrastructure.db.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 属性模板持久化对象。
 */
@Data
@TableName("attribute_template")
public class AttributeTemplatePO {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long categoryId;

    private String name;

    private String options;

    private Integer skuDimension;

    private Integer requiredFlag;

    private Long createdAt;

    private Long updatedAt;

    private Integer version;
}