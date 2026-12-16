package com.xingyun.training.product.infrastructure.db.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * <p> @description 属性模板持久化对象，对应表 attribute_template。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Data
@TableName("attribute_template")
public class AttributeTemplatePO {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long categoryId;
    private String name;
    /** 可选值的 JSON 字符串数组。 */
    private String options;
    /** 规格维度标记，1 是、0 否。 */
    private Integer skuDimension;
    /** 必填标记，1 是、0 否。 */
    private Integer requiredFlag;
    private Long createdAt;
    private Long updatedAt;
    private Integer version;
}
