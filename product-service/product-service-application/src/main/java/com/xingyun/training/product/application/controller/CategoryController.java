package com.xingyun.training.product.application.controller;

import com.xingyun.training.product.application.converter.CategoryRequestConverter;
import com.xingyun.training.product.application.converter.CategoryVOConverter;
import com.xingyun.training.product.application.domain.request.category.CategoryCreateRequestVO;
import com.xingyun.training.product.application.domain.request.category.CategoryUpdateRequestVO;
import com.xingyun.training.product.application.domain.response.category.CategoryVO;
import com.xingyun.training.product.client.facade.ProductFacade;
import com.xingyun.training.product.client.response.CategoryResponse;
import com.xingyun.training.product.common.api.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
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
 * <p> @description 类目 HTTP 控制器：只接收/返回 VO，并转交 Facade。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Tag(name = "类目接口", description = "类目新增、修改与树查询")
@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    private final ProductFacade productFacade;

    public CategoryController(ProductFacade productFacade) {
        this.productFacade = productFacade;
    }

    /** 新增类目。 */
    @Operation(summary = "新增类目", description = "同级不重名，父级须启用并自动计算层级")
    @PostMapping
    public ApiResponse<CategoryVO> create(@Valid @RequestBody CategoryCreateRequestVO vo) {
        ApiResponse<CategoryResponse> response = productFacade.createCategory(
                CategoryRequestConverter.INSTANCE.toRequest(vo));
        return ApiResponse.success(CategoryVOConverter.INSTANCE.toVO(response.getData()));
    }

    /** 修改类目。 */
    @Operation(summary = "修改类目", description = "局部更新；改父级防成环，禁止禁用仍有子类目的节点")
    @PutMapping("/{id}")
    public ApiResponse<CategoryVO> update(@PathVariable("id") Long id,
                                          @Valid @RequestBody CategoryUpdateRequestVO vo) {
        ApiResponse<CategoryResponse> response = productFacade.updateCategory(id,
                CategoryRequestConverter.INSTANCE.toRequest(vo));
        return ApiResponse.success(CategoryVOConverter.INSTANCE.toVO(response.getData()));
    }

    /** 类目树。 */
    @Operation(summary = "查询类目树", description = "一次查询并在内存 O(N) 组装多级树")
    @GetMapping("/tree")
    public ApiResponse<List<CategoryVO>> tree() {
        ApiResponse<List<CategoryResponse>> response = productFacade.categoryTree();
        List<CategoryVO> data = response.getData() == null ? null
                : response.getData().stream().map(CategoryVOConverter.INSTANCE::toVO).toList();
        return ApiResponse.success(data);
    }
}
