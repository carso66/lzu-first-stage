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
    /** 新父类目 id；不传表示保留原父级，传 0 表示移到根级。 */
    private Long parentId;
    private String name;
    private Integer sort;
    private Integer status;
}
