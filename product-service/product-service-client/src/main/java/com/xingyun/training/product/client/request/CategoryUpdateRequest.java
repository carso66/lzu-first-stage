package com.xingyun.training.product.client.request;

import lombok.Data;

/**
 * <p> @description 类目局部修改请求：字段为 null 表示保持原值。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Data
public class CategoryUpdateRequest {
    /** 新父编号；null 不修改，0 移到顶级，正数表示指定父类目。 */
    private Long parentId;

    /** 新名称，提供时去首尾空格后须为 1～64 字符。 */
    private String name;

    /** 新排序值；允许为 0 或负数，沿用现有整型排序语义。 */
    private Integer sort;

    /** 新启停状态，只接受 0 或 1；不对全部子孙级联修改。 */
    private Integer status;
}
