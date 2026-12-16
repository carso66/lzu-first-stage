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

    /** O(N) 组装类目树（一次查询）。 */
    List<CategoryResponse> tree();
}
