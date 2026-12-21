package com.xingyun.training.product.infrastructure.db.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 属性模板表 PO。
 */
@Data
@TableName("attribute_template")
public class AttributeTemplatePO {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long categoryId;

    private String name;

    /** 可选项，JSON 序列化字符串 */
    private String options;

    /** 1 规格 / 0 非规格 */
    private Integer skuDimension;

    /** 1 必填 / 0 非必填 */
    private Integer requiredFlag;

    private Long createdAt;

    private Long updatedAt;

    private Integer version;
}
