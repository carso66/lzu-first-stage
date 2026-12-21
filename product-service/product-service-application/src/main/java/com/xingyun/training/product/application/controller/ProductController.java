package com.xingyun.training.product.application.controller;

import com.xingyun.training.product.application.converter.ProductRequestConverter;
import com.xingyun.training.product.application.converter.ProductVOConverter;
import com.xingyun.training.product.application.domain.request.product.ProductCreateRequestVO;
import com.xingyun.training.product.application.domain.request.product.ProductPageRequestVO;
import com.xingyun.training.product.application.domain.response.product.ProductResponseVO;
import com.xingyun.training.product.client.facade.ProductFacade;
import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.common.api.ApiResponse;
import com.xingyun.training.product.common.api.PageResult;
import com.xingyun.training.product.common.domain.constants.ProductApiConstants;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 商品 HTTP 入口只负责路由、参数校验和 VO 转换，业务统一交给客户端门面。 */
@Tag(name = "商品接口", description = "商品发布、完整详情与分页查询")
@RestController
@RequestMapping(ProductApiConstants.PRODUCT_BASE)
public class ProductController {
    /** 只依赖对外门面，不绕过应用用例直接访问仓储。 */
    private final ProductFacade productFacade;

    public ProductController(ProductFacade productFacade) {
        this.productFacade = productFacade;
    }

    /** 创建草稿，真实有效卖家校验和主从事务均复用已审阅 Cmd。 */
    @Operation(summary = "发布商品", description = "需SELLER的Bearer Token，并实时确认账号和卖家档案启用。"
            + "真实sellerId由用户域确定，不接受客户端指定归属；创建状态固定DRAFT，不代表已上架。"
            + "直接类目须启用，仅检查其必填模板，不继承父模板。所有SKU合法且至少一个启用，"
            + "未传SKU状态默认启用，零价和零库存允许。未登录401，无权限403，无法可靠确认身份503且不保存。")
    @PostMapping
    public ApiResponse<ProductResponseVO> create(@Valid @RequestBody ProductCreateRequestVO vo) {
        ApiResponse<ProductResponse> response = productFacade.createProduct(
                ProductRequestConverter.INSTANCE.toRequest(vo));
        // 与已有类目/模板入口一致，只转换 data，保留门面的 code 和 message。
        return new ApiResponse<>(response.getCode(), response.getMessage(),
                ProductVOConverter.INSTANCE.toVO(response.getData()));
    }

    /** 登录买家/卖家均可读完整商品，不重跑发布规则，不请求用户服务。 */
    @Operation(summary = "查询商品详情", description = "需Bearer Token，买家和卖家均可查询。"
            + "返回真实DRAFT/ON/OFF及全部SKU，含禁用和零库存项；不重新校验卖家发布资格。"
            + "非法编号400，不存在404（业务码4101）。")
    @GetMapping(ProductApiConstants.PRODUCT_ID_PATH)
    public ApiResponse<ProductResponseVO> detail(
            @Parameter(description = "正整数商品编号") @PathVariable("id") Long id) {
        ApiResponse<ProductResponse> response = productFacade.detail(id);
        return new ApiResponse<>(response.getCode(), response.getMessage(),
                ProductVOConverter.INSTANCE.toVO(response.getData()));
    }

    /** 独立查询 VO 绑定 URL 参数，分页组装与状态解析仍交给既有只读用例。 */
    @Operation(summary = "分页查询商品", description = "需Bearer Token，买家和卖家均可查询。"
            + "默认page=1、size=10，size最多100，非法参数返回400且不自动纠正。"
            + "可按名称、精确状态及直接类目组合筛选，按商品id降序；不展开子类目。"
            + "返回全部SKU，含禁用和零库存项；不存在的正类目返回空页，末页之外保留total。"
            + "只读路径不重新校验卖家发布资格，不调用用户服务。")
    @GetMapping(ProductApiConstants.PRODUCT_PAGE_PATH)
    public ApiResponse<PageResult<ProductResponseVO>> page(
            @Valid @ParameterObject @ModelAttribute ProductPageRequestVO vo) {
        ApiResponse<PageResult<ProductResponse>> response = productFacade.page(
                ProductRequestConverter.INSTANCE.toPageRequest(vo));
        return new ApiResponse<>(response.getCode(), response.getMessage(),
                ProductVOConverter.INSTANCE.toVOPage(response.getData()));
    }
}
