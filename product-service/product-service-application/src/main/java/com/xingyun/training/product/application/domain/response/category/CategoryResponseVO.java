package com.xingyun.training.product.application.domain.response.category;

import lombok.Data;
import java.util.ArrayList;
import java.util.List;

/**
 * <p> @description 类目 HTTP 出参：树查询时 children 已嵌套装配。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Data
public class CategoryResponseVO {

    /** 类目 id */
    private Long id;

    /** 父类目 id，顶级为 0 */
    private Long parentId;

    /** 类目名称 */
    private String name;

    /** 层级 */
    private Integer level;

    /** 排序值 */
    private Integer sort;

    /** 状态码：1 启用 / 0 禁用 */
    private Integer status;

    /** 子类目，仅树查询填充 */
    private List<CategoryResponseVO> children = new ArrayList<>();
}