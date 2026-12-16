package com.xingyun.training.product.application.domain.request.category;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * <p> @description 修改类目 HTTP 入参：null 字段表示不修改。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Data
public class CategoryUpdateRequestVO {

    /** 类目 id */
    @NotNull(message = "类目 id 不能为空")
    private Long id;

    /** 父类目 id：null 不改，0 升为顶级，其他改父级 */
    private Long parentId;

    /** 类目名称，同级唯一 */
    private String name;

    /** 排序值 */
    private Integer sort;

    /** 状态码：1 启用 / 0 禁用 */
    private Integer status;
}