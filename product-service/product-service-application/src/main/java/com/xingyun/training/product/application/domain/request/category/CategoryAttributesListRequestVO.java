package com.xingyun.training.product.application.domain.request.category;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * <p> @description 查询类目已挂载属性 HTTP 入参。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Data
public class CategoryAttributesListRequestVO {

    /** 类目 id */
    @NotNull(message = "类目 id 不能为空")
    private Long categoryId;
}