package com.xingyun.training.product.application.facade.query;

import com.xingyun.training.product.client.response.CategoryResponse;

import java.util.List;

/**
 * 类目查询接口
 *
 * @author 令小刚
 */
public interface CategoryQueryFacade {

    /**
     * 查询完整类目树，同级按排序值升序排列
     *
     * @return 顶级结点列表，无数据时返回空列表
     */
    List<CategoryResponse> tree();
}