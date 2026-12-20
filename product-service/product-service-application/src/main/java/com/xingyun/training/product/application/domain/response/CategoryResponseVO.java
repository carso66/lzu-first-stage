package com.xingyun.training.product.application.domain.response;

import lombok.Data;

import java.util.List;

@Data
public class CategoryResponseVO {
    private Long id;

    private Long parentId;

    private String name;

    private Integer level;

    private Integer sort;

    private Integer status;

    private List<CategoryResponseVO> children;
}
