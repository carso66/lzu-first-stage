package com.xingyun.training.product.client.facade;

import com.xingyun.training.product.client.domain.request.category.CategoryCreateRequest;
import com.xingyun.training.product.client.domain.request.category.CategoryUpdateRequest;
import com.xingyun.training.product.client.domain.response.category.CategoryResponse;
import com.xingyun.training.product.common.domain.constants.ProductApiConstants;
import com.xingyun.training.product.common.domain.response.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

/**
 * <p> @description 类目对外 HTTP 与 Feign 契约。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
@FeignClient(name = "product-service", contextId = "categoryFacade")
public interface CategoryFacade {

    /** 新增类目。 */
    @PostMapping(ProductApiConstants.CATEGORIES)
    ApiResponse<CategoryResponse> createCategory(@RequestBody CategoryCreateRequest request);

    /** 修改类目。 */
    @PutMapping(ProductApiConstants.CATEGORY_DETAIL)
    ApiResponse<CategoryResponse> updateCategory(
            @PathVariable("id") Long id,
            @RequestBody CategoryUpdateRequest request);

    /** 查询类目树。 */
    @GetMapping(ProductApiConstants.CATEGORY_TREE)
    ApiResponse<List<CategoryResponse>> categoryTree();
}
