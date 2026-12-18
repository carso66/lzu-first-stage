package com.xingyun.training.product.application.config;

import com.xingyun.training.product.application.controller.ProductController;
import com.xingyun.training.product.application.controller.SkuController;
import com.xingyun.training.product.application.facade.cmd.ProductCmdFacade;
import com.xingyun.training.product.application.facade.impl.product.ProductFacadeImpl;
import com.xingyun.training.product.application.facade.query.ProductQueryFacade;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * <p> @description 验证 GlobalExceptionHandler 错误码映射、JSON 小数价格拦截及请求参数校验。
 *
 * @author : 李松岩
 * @date : 2026-12-17
 **/
class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;
    private ProductCmdFacade productCmdFacade;
    private ProductQueryFacade productQueryFacade;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
        productCmdFacade = mock(ProductCmdFacade.class);
        productQueryFacade = mock(ProductQueryFacade.class);
        var productFacade = new ProductFacadeImpl(productCmdFacade, productQueryFacade);
        mvc = MockMvcBuilders.standaloneSetup(new ProductController(productFacade), new SkuController(productFacade))
                .setControllerAdvice(handler)
                .build();
    }

    @ParameterizedTest
    @CsvSource({
            "SUCCESS, 200, 0",
            "PARAM_ERROR, 400, 400",
            "UNAUTHORIZED, 401, 401",
            "FORBIDDEN, 403, 403",
            "NOT_FOUND, 404, 404",
            "CONFLICT, 409, 409",
            "INTERNAL_ERROR, 500, 500",
            "CATEGORY_NOT_FOUND, 404, 4001",
            "CATEGORY_NAME_EXISTS, 409, 4002",
            "CATEGORY_CYCLE, 400, 4003",
            "ATTRIBUTE_REQUIRED, 400, 4004",
            "PRODUCT_NOT_FOUND, 404, 4101",
            "SKU_NOT_FOUND, 404, 4201",
            "STOCK_NOT_ENOUGH, 409, 4202"
    })
    void mapsAllErrorCodesToExpectedHttpStatus(ProductServiceErrorCode errorCode, int expectedHttp, int expectedCode) {
        // Arrange
        BizException exception = new BizException(errorCode);

        // Act
        var response = handler.handleBiz(exception);

        // Assert
        assertEquals(expectedHttp, response.getStatusCode().value());
        assertEquals(expectedCode, response.getBody().getCode());
    }

    @Test
    void mapsDuplicateKeyAndUnexpectedException() {
        // Arrange
        DuplicateKeyException duplicate = new DuplicateKeyException("uk_attribute_category_name");
        RuntimeException unexpected = new RuntimeException("boom");

        // Act
        var conflict = handler.handleDuplicate(duplicate);
        var internal = handler.handleOther(unexpected);

        // Assert
        assertEquals(409, conflict.getStatusCode().value());
        assertEquals(409, conflict.getBody().getCode());
        assertEquals(500, internal.getStatusCode().value());
        assertEquals(500, internal.getBody().getCode());
    }

    @Test
    void rejectsDecimalPriceWithHttp400BeforeFacade() throws Exception {
        // Arrange
        String body = """
                {
                  "name": "纯棉短袖 T 恤",
                  "categoryId": 3,
                  "attributes": {"颜色": "白色"},
                  "skus": [{"spec": "白色 M 码", "price": 99.5, "stock": 1}]
                }
                """;

        // Act
        var result = mvc.perform(post("/api/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));

        // Assert
        result.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
        verifyNoInteractions(productCmdFacade);
    }

    @Test
    void rejectsDecimalStockAndDeductQuantityWithHttp400() throws Exception {
        // Arrange
        String productBody = """
                {
                  "name": "T恤",
                  "categoryId": 3,
                  "skus": [{"spec": "白色", "price": 9900, "stock": 1.5}]
                }
                """;
        String deductBody = """
                {"quantity": 1.5}
                """;

        // Act
        var prodResult = mvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON).content(productBody));
        var deductResult = mvc.perform(post("/internal/skus/1/deduct").contentType(MediaType.APPLICATION_JSON).content(deductBody));

        // Assert
        prodResult.andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(400));
        deductResult.andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(400));
        verifyNoInteractions(productCmdFacade);
    }

    @Test
    void rejectsValidationAndTypeMismatchWithHttp400() throws Exception {
        // Arrange
        String emptySkusBody = """
                {
                  "name": "T恤",
                  "categoryId": 3,
                  "skus": []
                }
                """;

        // Act
        var emptySkusResult = mvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON).content(emptySkusBody));
        var mismatchResult = mvc.perform(get("/api/products/not-a-number"));

        // Assert
        emptySkusResult.andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(400));
        mismatchResult.andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(400));
        verifyNoInteractions(productCmdFacade, productQueryFacade);
    }
}
