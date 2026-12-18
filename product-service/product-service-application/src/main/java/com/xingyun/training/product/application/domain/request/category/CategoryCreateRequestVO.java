package com.xingyun.training.product.application.domain.request.category;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 创建类目的 HTTP 请求参数
 * @author 令小刚
 * @date 2026-12-17
 */
@Data
public class CategoryCreateRequestVO {

    /** 父类目编号（不传或传 0，表示创建顶级类目） */
    private Long parentId;

    /** 类目名称，不能为 null、空字符串或纯空白 */
    @NotBlank(message = "类目名不能为空")
    private String name;

    /** 排序值，不传时由业务层设置默认值 */
    private Integer sort;

    /** 创建状态；不传时默认启用，传入时只允许启用状态1 */
    private Integer status;
}
