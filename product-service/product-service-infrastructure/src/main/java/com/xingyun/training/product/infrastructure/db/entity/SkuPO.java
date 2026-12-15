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

    /** 主键，自增 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 所属商品 id */
    private Long productId;
    /** 规格描述 */
    private String spec;
    /** 单价，单位分 */
    private Long price;
    /** 库存 */
    private Integer stock;
    /** 状态码：1 可售 / 0 不可售 */
    private Integer status;
    /** 创建时间（毫秒） */
    private Long createdAt;
    /** 更新时间（毫秒） */
    private Long updatedAt;
    /** 版本号 */
    private Integer version;
}
