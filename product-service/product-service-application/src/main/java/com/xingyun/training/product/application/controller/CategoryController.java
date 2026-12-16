package com.xingyun.training.product.application.controller;

import com.xingyun.training.product.client.facade.ProductFacade;
import com.xingyun.training.product.client.request.CategoryCreateRequest;
import com.xingyun.training.product.client.request.CategoryUpdateRequest;
import com.xingyun.training.product.client.response.CategoryResponse;
import com.xingyun.training.product.common.api.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * <p> @description 类目 HTTP 控制器。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    private final ProductFacade productFacade;

    public CategoryController(ProductFacade productFacade) {
        this.productFacade = productFacade;
    }

    /** 新增类目。 */
    @PostMapping
    public ApiResponse<CategoryResponse> create(@Valid @RequestBody CategoryCreateRequest request) {
        return productFacade.createCategory(request);
    }

    /** 修改类目。 */
    @PutMapping("/{id}")
    public ApiResponse<CategoryResponse> update(@PathVariable("id") Long id,
                                                @RequestBody CategoryUpdateRequest request) {
        return productFacade.updateCategory(id, request);
    }

    /** 类目树。 */
    @GetMapping("/tree")
    public ApiResponse<List<CategoryResponse>> tree() {
        return productFacade.categoryTree();
    }
}
