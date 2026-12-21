package com.xingyun.training.product.infrastructure.db.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 商品主表映射，只保存主表字段，不将 SKU 列表写入同一列。
 *
 * @author 训练项目组
 * @date 2026-12-21
 */
@Data
@TableName("product")
public class ProductPO {
    /** 数据库自增主键。 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 已规范化的商品名称。 */
    private String name;
    /** 直接所属类目编号。 */
    private Long categoryId;
    /** 来自有效卖家能力的真实卖家编号，不是账号编号。 */
    private Long sellerId;
    /** 生命周期状态，保存枚举名称 DRAFT/ON/OFF。 */
    private String status;
    /** 属性 JSON 对象文本；不向 domain 暴露存储格式。 */
    private String attributes;
    /** 创建时间，毫秒。 */
    private Long createdAt;
    /** 更新时间，毫秒。 */
    private Long updatedAt;
    /** 版本字段；本批不宣称启用了乐观锁。 */
    private Integer version;
}
