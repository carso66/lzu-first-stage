package com.xingyun.training.product.client.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

/**
 * <p> @description 修改类目请求参数。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Data
public class CategoryUpdateRequest {
    /** 新父类目 id；不传表示保留原父级，传 0 表示移到根级。 */
    private Long parentId;
    private String name;
    private Integer sort;
    @Min(value = 0, message = "状态只能为 0 或 1")
    @Max(value = 1, message = "状态只能为 0 或 1")
    private Integer status;
}
