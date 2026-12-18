package com.xingyun.training.product.application.controller;

import com.xingyun.training.product.application.converter.CategoryRequestConverter;
import com.xingyun.training.product.application.converter.CategoryVOConverter;
import com.xingyun.training.product.application.domain.request.category.CategoryCreateRequestVO;
import com.xingyun.training.product.application.domain.request.category.CategoryUpdateRequestVO;
import com.xingyun.training.product.application.domain.response.category.CategoryResponseVO;
import com.xingyun.training.product.client.facade.CategoryFacade;
import com.xingyun.training.product.common.domain.constants.ProductApiConstants;
import com.xingyun.training.product.common.domain.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * <p> @description 类目 HTTP 入口。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
@Tag(name = "类目接口")
@RestController
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryFacade facade;

    /** 新增类目。 */
    @Operation(summary = "新增类目")
    @PostMapping(ProductApiConstants.CATEGORIES)
    public ApiResponse<CategoryResponseVO> createCategory(@Valid @RequestBody CategoryCreateRequestVO vo) {
        var response = facade.createCategory(CategoryRequestConverter.INSTANCE.toRequest(vo));
        return CategoryVOConverter.INSTANCE.toResponse(response);
    }

    /** 修改类目。 */
    @Operation(summary = "修改类目")
    @PutMapping(ProductApiConstants.CATEGORY_DETAIL)
    public ApiResponse<CategoryResponseVO> updateCategory(
            @PathVariable("id") Long id,
            @Valid @RequestBody CategoryUpdateRequestVO vo) {
        var response = facade.updateCategory(id, CategoryRequestConverter.INSTANCE.toRequest(vo));
        return CategoryVOConverter.INSTANCE.toResponse(response);
    }

    /** 查询类目树。 */
    @Operation(summary = "查询类目树")
    @GetMapping(ProductApiConstants.CATEGORY_TREE)
    public ApiResponse<List<CategoryResponseVO>> categoryTree() {
        var response = facade.categoryTree();
        return CategoryVOConverter.INSTANCE.toListResponse(response);
    }
}
