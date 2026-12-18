package com.xingyun.training.product.application.facade;

import com.xingyun.training.product.application.facade.cmd.CmdFacade;
import com.xingyun.training.product.application.facade.query.QueryFacade;
import com.xingyun.training.product.client.facade.ProductFacade;
import com.xingyun.training.product.client.request.AttributeTemplateCreateRequest;
import com.xingyun.training.product.client.request.CategoryCreateRequest;
import com.xingyun.training.product.client.request.CategoryUpdateRequest;
import com.xingyun.training.product.client.request.ProductCreateRequest;
import com.xingyun.training.product.client.request.StockDeductRequest;
import com.xingyun.training.product.client.response.AttributeTemplateResponse;
import com.xingyun.training.product.client.response.CategoryResponse;
import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.client.response.SkuResponse;
import com.xingyun.training.product.common.api.ApiResponse;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.api.PageResult;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.model.attribute.AttributeTemplate;
import com.xingyun.training.product.domain.model.category.Category;
import com.xingyun.training.product.domain.model.product.Price;
import com.xingyun.training.product.domain.model.product.Product;
import com.xingyun.training.product.domain.model.product.Sku;
import com.xingyun.training.product.domain.model.product.Stock;
import jakarta.validation.Valid;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ProductFacadeImpl implements ProductFacade {
    private final CmdFacade commands;
    private final QueryFacade queries;

    public ProductFacadeImpl(CmdFacade commands, QueryFacade queries) {
        this.commands = commands;
        this.queries = queries;
    }

    @Override
    public ApiResponse<CategoryResponse> createCategory(@Valid CategoryCreateRequest request) {
        Category category = new Category();
        category.setParentId(request.getParentId());
        category.setName(request.getName());
        category.setSort(request.getSort() == null ? 0 : request.getSort());
        category.setStatus(request.getStatus() == null ? CommonStatus.ENABLED : CommonStatus.from(request.getStatus()));
        return ApiResponse.success(categoryResponse(commands.createCategory(category)));
    }

    @Override
    public ApiResponse<CategoryResponse> updateCategory(Long id, CategoryUpdateRequest request) {
        Category category = new Category();
        category.setParentId(request.getParentId());
        category.setName(request.getName());
        category.setSort(request.getSort());
        category.setStatus(request.getStatus() == null ? null : CommonStatus.from(request.getStatus()));
        return ApiResponse.success(categoryResponse(commands.updateCategory(id, category)));
    }

    @Override
    public ApiResponse<List<CategoryResponse>> categoryTree() {
        List<Category> categories = queries.categoryTree();
        Map<Long, CategoryResponse> nodes = new HashMap<>(categories.size());
        for (Category category : categories) {
            nodes.put(category.getId(), categoryResponse(category));
        }
        List<CategoryResponse> roots = new ArrayList<>();
        for (Category category : categories) {
            CategoryResponse node = nodes.get(category.getId());
            CategoryResponse parent = category.getParentId() == null || category.getParentId() == 0
                    ? null : nodes.get(category.getParentId());
            if (parent == null) {
                roots.add(node);
            } else {
                parent.getChildren().add(node);
            }
        }
        return ApiResponse.success(roots);
    }

    @Override
    public ApiResponse<AttributeTemplateResponse> createAttributeTemplate(@Valid AttributeTemplateCreateRequest request) {
        AttributeTemplate template = new AttributeTemplate();
        template.setCategoryId(request.getCategoryId());
        template.setName(request.getName());
        template.setOptions(request.getOptions());
        template.setSkuDimension(request.getSkuDimension());
        template.setRequired(request.getRequired());
        return ApiResponse.success(templateResponse(commands.createTemplate(template)));
    }

    @Override
    public ApiResponse<List<AttributeTemplateResponse>> listAttributeTemplates(Long categoryId) {
        return ApiResponse.success(queries.listTemplates(categoryId).stream()
                .map(ProductFacadeImpl::templateResponse).toList());
    }

    @Override
    public ApiResponse<ProductResponse> createProduct(@Valid ProductCreateRequest request) {
        Product product = new Product();
        product.setName(request.getName());
        product.setCategoryId(request.getCategoryId());
        product.setAttributes(request.getAttributes());
        product.setSkus(request.getSkus().stream().map(skuRequest -> {
            Sku sku = new Sku();
            sku.setSpec(skuRequest.getSpec());
            sku.setPrice(new Price(skuRequest.getPrice()));
            sku.setStock(new Stock(skuRequest.getStock()));
            sku.setStatus(1);
            return sku;
        }).toList());
        Product saved = commands.publish(product);
        saved.setSkus(queries.detail(saved.getId()).getSkus());
        return ApiResponse.success(productResponse(saved));
    }

    @Override
    public ApiResponse<ProductResponse> detail(Long id) {
        return ApiResponse.success(productResponse(queries.detail(id)));
    }

    @Override
    public ApiResponse<PageResult<ProductResponse>> page(
            int page, int size, String keyword, String status, Long categoryId) {
        ProductStatus productStatus = null;
        if (status != null && !status.isBlank()) {
            try {
                productStatus = ProductStatus.valueOf(status);
            } catch (IllegalArgumentException e) {
                throw new BizException(ErrorCode.PARAM_ERROR, "商品状态无效");
            }
        }
        PageResult<Product> result = queries.page(page, size, keyword, productStatus, categoryId);
        List<ProductResponse> list = result.getList().stream().map(ProductFacadeImpl::productResponse).toList();
        return ApiResponse.success(PageResult.of(list, result.getTotal(), result.getPage(), result.getSize()));
    }

    @Override
    public ApiResponse<Void> onShelf(Long id) {
        commands.onShelf(id);
        return ApiResponse.success();
    }

    @Override
    public ApiResponse<Void> offShelf(Long id) {
        commands.offShelf(id);
        return ApiResponse.success();
    }

    @Override
    public ApiResponse<SkuResponse> getSku(Long skuId) {
        return ApiResponse.success(skuResponse(queries.sku(skuId)));
    }

    @Override
    public ApiResponse<Boolean> deductStock(Long skuId, @Valid StockDeductRequest request) {
        return ApiResponse.success(commands.deductStock(skuId, request.getQuantity()));
    }

    static CategoryResponse categoryResponse(Category category) {
        CategoryResponse response = new CategoryResponse();
        response.setId(category.getId());
        response.setParentId(category.getParentId());
        response.setName(category.getName());
        response.setLevel(category.getLevel());
        response.setSort(category.getSort());
        response.setStatus(category.getStatus() == null ? null : category.getStatus().getCode());
        return response;
    }

    private static AttributeTemplateResponse templateResponse(AttributeTemplate template) {
        AttributeTemplateResponse response = new AttributeTemplateResponse();
        response.setId(template.getId());
        response.setCategoryId(template.getCategoryId());
        response.setName(template.getName());
        response.setOptions(template.getOptions());
        response.setSkuDimension(template.getSkuDimension());
        response.setRequired(template.getRequired());
        return response;
    }

    private static ProductResponse productResponse(Product product) {
        ProductResponse response = new ProductResponse();
        response.setId(product.getId());
        response.setName(product.getName());
        response.setCategoryId(product.getCategoryId());
        response.setStatus(product.getStatus() == null ? null : product.getStatus().name());
        response.setAttributes(product.getAttributes());
        response.setSkus(product.getSkus() == null ? List.of()
                : product.getSkus().stream().map(ProductFacadeImpl::skuResponse).toList());
        return response;
    }

    private static SkuResponse skuResponse(Sku sku) {
        SkuResponse response = new SkuResponse();
        response.setId(sku.getId());
        response.setProductId(sku.getProductId());
        response.setSpec(sku.getSpec());
        response.setPrice(sku.getPrice() == null ? null : sku.getPrice().cents());
        response.setStock(sku.getStock() == null ? null : sku.getStock().quantity());
        response.setStatus(sku.getStatus());
        return response;
    }
}
