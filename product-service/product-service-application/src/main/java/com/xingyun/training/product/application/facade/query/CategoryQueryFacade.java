package com.xingyun.training.product.application.facade.query;

import com.xingyun.training.product.client.response.CategoryResponse;
import java.util.List;

/** 类目树查询用例。 */
public interface CategoryQueryFacade {
    List<CategoryResponse> tree();
}
