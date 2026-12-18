package com.xingyun.training.product.client.request;

import lombok.Data;

/**
 * <p> @description 请求参数。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Data
public class CategoryUpdateRequest {
    /** null 保留原父类目，0 表示调整为顶级类目。 */
    private Long parentId;
    private String name;
    private Integer sort;
    private Integer status;
}
