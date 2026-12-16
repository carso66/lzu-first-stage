package com.xingyun.training.product.application.controller;

import com.xingyun.training.product.application.converter.CategoryRequestConverter;
import com.xingyun.training.product.application.converter.CategoryVOConverter;
import com.xingyun.training.product.application.domain.request.category.CategoryAttributesListRequestVO;
import com.xingyun.training.product.application.domain.request.category.CategoryAttributesSaveRequestVO;
import com.xingyun.training.product.application.domain.request.category.CategoryCreateRequestVO;
import com.xingyun.training.product.application.domain.request.category.CategoryUpdateRequestVO;
import com.xingyun.training.product.application.domain.response.category.CategoryAttributeResponseVO;
import com.xingyun.training.product.application.domain.response.category.CategoryResponseVO;
import com.xingyun.training.product.client.facade.ProductFacade;
import com.xingyun.training.product.client.response.CategoryAttributeResponse;
import com.xingyun.training.product.client.response.CategoryResponse;
import com.xingyun.training.product.common.domain.response.ApiResponse;
import com.xingyun.training.product.common.util.ResponseUtil;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * <p> @description 类目 HTTP 控制器：只做路由、@Valid 校验与 VO <-> Request/Response 转换，零业务逻辑；
 * <p> 只依赖 FacadeImpl，禁止越层直调 Cmd/Query/Domain/Repository（§三.1）。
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

    /**
     * 新增类目。
     */
    @PostMapping("/create")
    public ApiResponse<CategoryResponseVO> create(@Valid @RequestBody CategoryCreateRequestVO vo) {
        return ResponseUtil.success(CategoryVOConverter.INSTANCE.toVO(
                productFacade.createCategory(CategoryRequestConverter.INSTANCE.toRequest(vo)).getData()));
    }

    /**
     * 修改类目（parentId 语义：null 不改、0 升顶级、其他改父并防成环）。
     */
    @PostMapping("/update")
    public ApiResponse<CategoryResponseVO> update(@Valid @RequestBody CategoryUpdateRequestVO vo) {
        return ResponseUtil.success(CategoryVOConverter.INSTANCE.toVO(
                productFacade.updateCategory(CategoryRequestConverter.INSTANCE.toRequest(vo)).getData()));
    }

    /**
     * 类目树：一次查询 + O(N) 内存组装。
     */
    @PostMapping("/tree")
    public ApiResponse<List<CategoryResponseVO>> tree() {
        List<CategoryResponse> data = productFacade.categoryTree().getData();
        List<CategoryResponseVO> list = data == null
                ? List.of()
                : data.stream().map(CategoryVOConverter.INSTANCE::toVO).toList();
        return ResponseUtil.success(list);
    }

    /**
     * 覆盖保存类目属性：请求体即最终集合，未出现的属性即解绑。
     */
    @PostMapping("/attributes/save")
    public ApiResponse<List<CategoryAttributeResponseVO>> saveAttributes(
            @Valid @RequestBody CategoryAttributesSaveRequestVO vo) {
        List<CategoryAttributeResponse> data =
                productFacade.saveCategoryAttributes(CategoryRequestConverter.INSTANCE.toRequest(vo)).getData();
        return ResponseUtil.success(toAttributeVOList(data));
    }

    /**
     * 查询类目已挂载属性。
     */
    @PostMapping("/attributes/list")
    public ApiResponse<List<CategoryAttributeResponseVO>> listAttributes(
            @Valid @RequestBody CategoryAttributesListRequestVO vo) {
        List<CategoryAttributeResponse> data =
                productFacade.listCategoryAttributes(CategoryRequestConverter.INSTANCE.toRequest(vo)).getData();
        return ResponseUtil.success(toAttributeVOList(data));
    }

    /**
     * 属性响应列表转 VO 列表（null 安全）。
     */
    private List<CategoryAttributeResponseVO> toAttributeVOList(List<CategoryAttributeResponse> data) {
        return data == null ? List.of() : data.stream().map(CategoryVOConverter.INSTANCE::toVO).toList();
    }
}
