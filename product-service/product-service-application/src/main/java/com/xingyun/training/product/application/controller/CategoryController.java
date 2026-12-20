package com.xingyun.training.product.application.controller;

import com.xingyun.training.product.application.converter.CategoryRequestConverter;
import com.xingyun.training.product.application.converter.CategoryVOConverter;
import com.xingyun.training.product.application.domain.request.category.CategoryCreateRequestVO;
import com.xingyun.training.product.application.domain.response.category.CategoryResponseVO;
import com.xingyun.training.product.client.facade.ProductFacade;
import com.xingyun.training.product.client.request.CategoryCreateRequest;
import com.xingyun.training.product.client.response.CategoryResponse;
import com.xingyun.training.product.common.api.ApiResponse;
import com.xingyun.training.product.common.domain.constants.ProductApiConstants;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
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
        description = "商品类目管理，当前已实现新增类目和查询类目树"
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

