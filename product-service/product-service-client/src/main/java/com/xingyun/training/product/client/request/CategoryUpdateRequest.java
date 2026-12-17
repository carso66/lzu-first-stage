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
    private Long parentId;
    private String name;
    private Integer sort;
    private Integer status;
}
