package com.xingyun.training.product.infrastructure.db.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * SKU 单表映射；PO 使用整数，领域对象通过转换器使用 Price/Stock。
 *
 * @author 训练项目组
 * @date 2026-12-21
 */
@Data
@TableName("sku")
public class SkuPO {
    /** 数据库自增主键。 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 所属商品编号，商品主表插入后由领域门面回填。 */
    private Long productId;
    /** 可选规格描述，原样保存。 */
    private String spec;
    /** 非负整数分。 */
    private Long price;
    /** 非负库存数量。 */
    private Integer stock;
    /** SKU 启停状态：1 启用，0 禁用，与商品上下架独立。 */
    private Integer status;
    /** 创建时间，毫秒。 */
    private Long createdAt;
    /** 更新时间，毫秒。 */
    private Long updatedAt;
    /** 版本字段，本批不配置自动乐观锁。 */
    private Integer version;
}
