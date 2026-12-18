package com.xingyun.training.product.infrastructure.db.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * <p> @description 商品持久化对象，对应表 product。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
@Data
@TableName("product")
public class ProductPO {

    /** 自增主键。 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 商品名称。 */
    private String name;

    /** 所属类目 ID。 */
    private Long categoryId;

    /** 商品状态，DRAFT、ON 或 OFF。 */
    private String status;

    /** 属性值的 JSON 对象。 */
    private String attributes;

    /** 创建时间，单位为毫秒。 */
    private Long createdAt;

    /** 更新时间，单位为毫秒。 */
    private Long updatedAt;

    /** 版本号。 */
    private Integer version;
}
