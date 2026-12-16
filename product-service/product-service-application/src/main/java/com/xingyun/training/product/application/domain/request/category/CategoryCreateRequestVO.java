package com.xingyun.training.product.application.domain.request.category;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * <p> @description 新增类目 HTTP 请求。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
@Data
public class CategoryCreateRequestVO {

    /** 父类目 ID，顶级为 0。 */
    private Long parentId;

    /** 名称。 */
    @NotBlank(message = "类目名不能为空")
    private String name;

    /** 同级排序值。 */
    private Integer sort;

    /** 启停状态。 */
    private Integer status;
}
