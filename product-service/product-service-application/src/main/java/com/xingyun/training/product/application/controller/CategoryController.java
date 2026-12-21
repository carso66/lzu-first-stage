package com.xingyun.training.product.application.controller;

import com.xingyun.training.product.application.converter.CategoryRequestConverter;
import com.xingyun.training.product.application.converter.CategoryVOConverter;
import com.xingyun.training.product.application.domain.request.category.CategoryCreateRequestVO;
import com.xingyun.training.product.application.domain.request.category.CategoryUpdateRequestVO;
import com.xingyun.training.product.application.domain.response.category.CategoryResponseVO;
import com.xingyun.training.product.client.facade.ProductFacade;
import com.xingyun.training.product.client.request.CategoryCreateRequest;
import com.xingyun.training.product.client.request.CategoryUpdateRequest;
import com.xingyun.training.product.client.response.CategoryResponse;
import com.xingyun.training.product.common.api.ApiResponse;
import com.xingyun.training.product.common.domain.constants.ProductApiConstants;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.util.List;

/**
 * 类目 HTTP 控制器
 *
 * @author 令小刚
 * @date 2026-12-17
 */
@Tag(
        name = "类目接口",
        description = "商品类目管理：新增类目、修改类目和查询类目树"
)
@RestController
@RequestMapping(ProductApiConstants.CATEGORY_BASE)
public class CategoryController {

    /** 通过对外门面访问业务能力，不直接调用 Cmd 或仓储 */
    private final ProductFacade productFacade;

    /** 通过构造方法注入商品门面 */
    public CategoryController(ProductFacade productFacade) {
        this.productFacade = productFacade;
    }

    /**
     * 创建类目：校验入口参数，转换对象并调用门面
     *
     */
    @Operation(
            summary = "新增类目",
            description = "需携带 SELLER 角色的 Bearer Token，买家无权创建。parentId 不传或为0时创建顶级类目；" +
                    "新增类目默认启用，同一父类目下名称不能重复。"
    )
    @PostMapping
    public ApiResponse<CategoryResponseVO> create(
            @Valid @RequestBody CategoryCreateRequestVO vo) {

        // 将 HTTP 参数转换成内部接口请求
        CategoryCreateRequest request =
                CategoryRequestConverter.INSTANCE.toRequest(vo);

        // 通过门面调用已经完成的创建流程
        ApiResponse<CategoryResponse> response =
                productFacade.createCategory(request);

        // 将内部响应数据转换成 HTTP 响应数据
        CategoryResponseVO data =
                CategoryVOConverter.INSTANCE.toVO(response.getData());

        // 保留原相应的状态码和消息，只转换 data 的类型
        return new ApiResponse<>(
                response.getCode(), response.getMessage(), data
        );
    }

    /** 修改指定类目，入口只负责参数转换与响应转换，业务规则由 Cmd 统一处理。 */
    @Operation(
            summary = "修改类目",
            description = "需携带 SELLER 角色的 Bearer Token。字段省略或为null表示不修改；"
                    + "parentId=0移到顶级，正数指定启用的父类目。移动时同步子孙层级；"
                    + "不允许将自己或子孙作为父节点。同级名称不能重复，禁用不级联子孙。"
    )
    @PutMapping(ProductApiConstants.CATEGORY_ID_PATH)
    public ApiResponse<CategoryResponseVO> update(@PathVariable("id") Long id,
                                                 @Valid @RequestBody CategoryUpdateRequestVO vo) {
        // HTTP VO 与内部 Request 分层隔离；不将修改请求错误地套用创建默认值。
        CategoryUpdateRequest request = CategoryRequestConverter.INSTANCE.toRequest(vo);
        ApiResponse<CategoryResponse> response = productFacade.updateCategory(id, request);

        // 复用现有响应转换器，保留统一响应码与消息。
        CategoryResponseVO data = CategoryVOConverter.INSTANCE.toVO(response.getData());
        return new ApiResponse<>(response.getCode(), response.getMessage(), data);
    }

    /**
     * 查询类目树，并将内部响应转换为 HTTP 响应
     *
     * @return 完整类目树，无数据时 data 为空列表
     */
    @Operation(
            summary = "查询类目树",
            description = "需携带 Bearer Token。返回全部状态的完整类目树，"
                    + "同级按排序值升序排列，无数据时返回空列表。"
    )
    @GetMapping(ProductApiConstants.CATEGORY_TREE_PATH)
    public ApiResponse<List<CategoryResponseVO>> tree() {

        // 通过对外门面访问查询用例，不绕过门面直接调用 Query。
        ApiResponse<List<CategoryResponse>> response =
                productFacade.categoryTree();

        // 转换顶级列表及其各级子节点，不向 HTTP 返回内部 Response。
        List<CategoryResponseVO> data =
                CategoryVOConverter.INSTANCE.toVOList(response.getData());

        // 保留门面响应的状态码和消息，只转换数据类型。
        return new ApiResponse<>(
                response.getCode(), response.getMessage(), data
        );
    }
}

