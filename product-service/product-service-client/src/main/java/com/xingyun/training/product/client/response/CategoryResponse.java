package com.xingyun.training.product.client.response;

import lombok.Data;
import java.util.ArrayList;
import java.util.List;

/**
 * <p> @description 响应结果。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Data
public class CategoryResponse {
    private Long id;
    private Long parentId;
    private String name;
    private Integer level;
    private Integer sort;
    private Integer status;
    private List<CategoryResponse> children = new ArrayList<>();
}
