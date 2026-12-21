package com.xingyun.training.product.application.facade.query;

import com.xingyun.training.product.client.response.CategoryResponse;

import java.util.List;

/**
 * <p> @description 类目读操作门面。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public interface CategoryQueryFacade {

    /** 类目树（O(N) 一次查询组装）。 */
    List<CategoryResponse> tree();
}
