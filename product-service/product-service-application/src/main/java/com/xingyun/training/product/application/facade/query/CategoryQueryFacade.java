package com.xingyun.training.product.application.facade.query;

import com.xingyun.training.product.client.request.CategoryAttributesListRequest;
import com.xingyun.training.product.client.response.CategoryAttributeResponse;
import com.xingyun.training.product.client.response.CategoryResponse;

import java.util.List;

/**
 * <p> @description 类目读操作门面。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public interface CategoryQueryFacade {

    /**
     * 类目树：一次查询 + O(N) 内存组装，禁止递归查库。
     */
    List<CategoryResponse> tree();

    /**
     * 查询类目已挂载属性：关系字段 + 属性定义 enrich 回填。
     */
    List<CategoryAttributeResponse> listAttributes(CategoryAttributesListRequest request);
}
