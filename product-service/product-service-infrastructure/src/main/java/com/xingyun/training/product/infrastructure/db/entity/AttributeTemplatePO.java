package com.xingyun.training.product.infrastructure.db.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * <p> @description 属性模板持久化对象，对应表 attribute_template。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
@Data
@TableName("attribute_template")
public class AttributeTemplatePO {

    /** 自增主键。 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属类目 ID。 */
    private Long categoryId;

    /** 属性名称。 */
    private String name;

    /** 可选值的 JSON 字符串数组。 */
    private String options;

    /** 规格维度标记，1 是、0 否。 */
    private Integer skuDimension;

    /** 必填标记，1 是、0 否。 */
    private Integer requiredFlag;

    /** 创建时间，单位为毫秒。 */
    private Long createdAt;

    /** 更新时间，单位为毫秒。 */
    private Long updatedAt;

    /** 版本号。 */
    private Integer version;
}
