package com.xingyun.training.product.infrastructure.db.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * <p> @description 属性池持久化对象，对应表 attribute。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Data
@TableName("attribute")
public class AttributePO {

    /** 主键，自增 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 属性名，属性池内唯一 */
    private String name;
    /** 可选值 JSON 数组 */
    private String options;
    /** 是否参与 SKU 规格：1 是 / 0 否 */
    private Integer skuDimension;
    /** 创建时间（毫秒） */
    private Long createdAt;
    /** 更新时间（毫秒） */
    private Long updatedAt;
    /** 版本号 */
    private Integer version;
}
