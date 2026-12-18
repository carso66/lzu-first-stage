package com.xingyun.training.product.application.controller;

import com.xingyun.training.product.application.config.GlobalExceptionHandler;
import com.xingyun.training.product.application.facade.cmd.CategoryCmdFacade;
import com.xingyun.training.product.application.facade.cmd.ProductCmdFacade;
import com.xingyun.training.product.application.facade.impl.category.CategoryFacadeImpl;
import com.xingyun.training.product.application.facade.impl.product.ProductFacadeImpl;
import com.xingyun.training.product.application.facade.query.CategoryQueryFacade;
import com.xingyun.training.product.application.facade.query.ProductQueryFacade;
import com.xingyun.training.product.client.domain.request.category.CategoryUpdateRequest;
import com.xingyun.training.product.client.domain.request.product.StockDeductRequest;
import com.xingyun.training.product.client.domain.response.category.CategoryResponse;
import com.xingyun.training.product.client.domain.response.product.ProductResponse;
import com.xingyun.training.product.client.domain.response.product.SkuResponse;
import com.xingyun.training.product.common.domain.dto.PageResult;
import com.xingyun.training.product.common.domain.dto.product.SkuDTO;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * <p> @description 验证 HTTP 参数通过 VO 和公开门面传入读写门面，并核对响应结构。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
class ProductContractTest {

    private final CategoryCmdFacade categoryCmd = mock(CategoryCmdFacade.class);
    private final ProductCmdFacade productCmd = mock(ProductCmdFacade.class);
    private final ProductQueryFacade productQuery = mock(ProductQueryFacade.class);
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        var categoryFacade = new CategoryFacadeImpl(categoryCmd, mock(CategoryQueryFacade.class));
        var productFacade = new ProductFacadeImpl(productCmd, productQuery);
        mvc = MockMvcBuilders.standaloneSetup(new CategoryController(categoryFacade),
                        new ProductController(productFacade), new SkuController(productFacade))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void preservesExplicitRootParentId() throws Exception {
        // Arrange
        CategoryUpdateRequest request = new CategoryUpdateRequest();
        request.setParentId(0L);
        CategoryResponse category = new CategoryResponse();
        category.setId(3L);
        category.setParentId(0L);
        when(categoryCmd.updateCategory(3L, request)).thenReturn(category);

        // Act
        var result = mvc.perform(put("/api/categories/3")
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"parentId":0}
                        """));

        // Assert
        verify(categoryCmd).updateCategory(3L, request);
        result.andExpect(status().isOk()).andExpect(jsonPath("$.data.parentId").value(0));
    }

    @Test
    void preservesOmittedParentId() throws Exception {
        // Arrange
        CategoryUpdateRequest request = new CategoryUpdateRequest();
        request.setSort(2);

        // Act
        mvc.perform(put("/api/categories/3")
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"sort":2}
                        """));

        // Assert
        verify(categoryCmd).updateCategory(3L, request);
    }

    @Test
    void forwardsCategoryFilterAndMapsNestedSkus() throws Exception {
        // Arrange
        SkuDTO sku = new SkuDTO();
        sku.setPrice(9900L);
        ProductResponse product = new ProductResponse();
        product.setCategoryId(3L);
        product.setSkus(List.of(sku));
        when(productQuery.page(1, 10, null, null, 3L))
                .thenReturn(PageResult.of(List.of(product), 1L, 1, 10));

        // Act
        var result = mvc.perform(get("/api/products/page").param("categoryId", "3"));

        // Assert
        verify(productQuery).page(1, 10, null, null, 3L);
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.list[0].categoryId").value(3))
                .andExpect(jsonPath("$.data.list[0].skus[0].price").value(9900));
    }

    @Test
    void supportsPageWithoutCategoryFilter() throws Exception {
        // Arrange
        when(productQuery.page(2, 5, "T恤", "ON", null))
                .thenReturn(PageResult.of(List.of(), 0L, 2, 5));

        // Act
        var result = mvc.perform(get("/api/products/page").param("page", "2").param("size", "5")
                .param("keyword", "T恤").param("status", "ON"));

        // Assert
        verify(productQuery).page(2, 5, "T恤", "ON", null);
        result.andExpect(status().isOk()).andExpect(jsonPath("$.data.list").isEmpty());
    }

    @Test
    void exposesAllTradingSkuFields() throws Exception {
        // Arrange
        SkuResponse sku = new SkuResponse();
        sku.setId(9L);
        sku.setProductId(5L);
        sku.setPrice(9900L);
        sku.setStock(0);
        sku.setSpec("白色 M");
        sku.setStatus(1);
        when(productQuery.getSku(9L)).thenReturn(sku);

        // Act
        var result = mvc.perform(get("/internal/skus/9"));

        // Assert
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(9))
                .andExpect(jsonPath("$.data.productId").value(5))
                .andExpect(jsonPath("$.data.price").value(9900))
                .andExpect(jsonPath("$.data.stock").value(0))
                .andExpect(jsonPath("$.data.spec").value("白色 M"))
                .andExpect(jsonPath("$.data.status").value(1));
    }

    @Test
    void returnsConflictForInsufficientStock() throws Exception {
        // Arrange
        StockDeductRequest request = new StockDeductRequest();
        request.setQuantity(1);
        when(productCmd.deductStock(9L, request))
                .thenThrow(new BizException(ProductServiceErrorCode.STOCK_NOT_ENOUGH));

        // Act
        var result = mvc.perform(post("/internal/skus/9/deduct")
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"quantity":1}
                        """));

        // Assert
        verify(productCmd).deductStock(9L, request);
        result.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value(4202));
    }
}
