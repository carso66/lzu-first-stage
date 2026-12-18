package com.xingyun.training.product.application.domain.response.category;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * <p> @description 类目 HTTP 响应。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
@Data
public class CategoryResponseVO {

    /** 主键。 */
    private Long id;

    /** 父类目 ID，顶级为 0。 */
    private Long parentId;

    /** 名称。 */
    private String name;

    /** 类目层级。 */
    private Integer level;

    /** 同级排序值。 */
    private Integer sort;

    /** 启停状态。 */
    private Integer status;

    /** 子类目列表。 */
    private List<CategoryResponseVO> children = new ArrayList<>();
}
