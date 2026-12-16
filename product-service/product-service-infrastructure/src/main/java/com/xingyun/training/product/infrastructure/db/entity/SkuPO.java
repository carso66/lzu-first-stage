package com.xingyun.training.product.infrastructure.db.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * <p> @description SKU持久化对象，对应表 sku。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
@Data
@TableName("sku")
public class SkuPO {

    /** 自增主键。 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属商品 ID。 */
    private Long productId;

    /** 规格描述。 */
    private String spec;

    /** 单价，单位为分。 */
    private Long price;

    /** 库存数量，单位为件。 */
    private Integer stock;

    /** 启停状态，1 启用、0 禁用。 */
    private Integer status;

    /** 创建时间，单位为毫秒。 */
    private Long createdAt;

    /** 更新时间，单位为毫秒。 */
    private Long updatedAt;

    /** 版本号。 */
    private Integer version;
}
