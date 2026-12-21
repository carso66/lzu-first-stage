package com.xingyun.training.product.infrastructure.db.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** 属性模板持久化对象；集合与布尔值在数据库中分别保存为 JSON 文本和 0/1。 */
@Data
@TableName("attribute_template")
public class AttributeTemplatePO {
    /** 数据库自增编号。 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属类目编号。 */
    private Long categoryId;

    /** 已由领域规则规范化的属性名称。 */
    private String name;

    /** 可选值 JSON 数组文本，不向领域层暴露此存储格式。 */
    private String options;

    /** 是否规格维度：1 是，0 否。 */
    private Integer skuDimension;

    /** 是否必填：对应 required_flag 列，避免使用数据库关键字 required。 */
    private Integer requiredFlag;

    /** 创建时间，毫秒。 */
    private Long createdAt;

    /** 更新时间，毫秒。 */
    private Long updatedAt;

    /** 初始版本号；仅有字段不代表已经启用乐观锁。 */
    private Integer version;
}
