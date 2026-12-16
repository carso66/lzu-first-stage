package com.xingyun.training.product.application.domain.request.category;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * <p> @description 新增类目 HTTP 入参：只在本层做参数校验，转成 client Request 后交给 Facade。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Data
public class CategoryCreateRequestVO {

    /** 父类目 id，顶级传 0 或不传 */
    private Long parentId;

    /** 类目名称，同级唯一 */
    @NotBlank(message = "类目名不能为空")
    private String name;

    /** 排序值，不传按 0 处理 */
    private Integer sort;

    /** 状态码：1 启用 / 0 禁用，不传默认启用 */
    private Integer status;
}