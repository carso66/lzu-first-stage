package com.xingyun.training.product.client.request;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * <p> @description 查询类目已挂载属性请求。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Data
public class CategoryAttributesListRequest {

    /** 类目 id */
    @NotNull(message = "类目 id 不能为空")
    private Long categoryId;
}
