package com.xingyun.training.product.application.domain.response.category;

import com.xingyun.training.product.client.response.CategoryResponse;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 类目的 HTTP 响应数据。
 * @author 令小刚
 * @date 2026-12-17
 */
@Data
public class CategoryResponseVO {

    /** 类目编号 */
    private Long id;

    /** 父类目编号；顶级类目为 0 */
    private Long parentId;

    /** 类名名称 */
    private String name;

    /** 类目层级：顶级类目为 1 */
    private Integer level;

    /** 排序值。 */
    private Integer sort;

    /** 状态：1 启用，0 禁用 */
    private Integer status;

    /** 子类目：创建成功时为空列表，后续查询类目树时复用。 */
    private List<CategoryResponseVO> children = new ArrayList<>();
}
