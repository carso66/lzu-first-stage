package com.xingyun.training.product.infrastructure.db.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * <p> @description SKU 持久化对象，对应表 sku。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Data
@TableName("sku")
public class SkuPO {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long productId;
    private String spec;
    /** 单价，单位为分。 */
    private Long price;
    /** 库存数量，单位为件。 */
    private Integer stock;
    /** 启停状态，1 启用、0 禁用。 */
    private Integer status;
    private Long createdAt;
    private Long updatedAt;
    private Integer version;
}
