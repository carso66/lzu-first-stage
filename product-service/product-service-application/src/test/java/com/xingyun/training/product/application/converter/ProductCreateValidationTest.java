package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.client.request.ProductCreateRequest;
import com.xingyun.training.product.client.request.SkuRequest;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 验证 client 契约的嵌套约束确实执行；不替代应用规则或后续 HTTP 数字绑定测试。
 *
 * @author 训练项目组
 * @date 2026-12-21
 */
class ProductCreateValidationTest {
    private static final ValidatorFactory FACTORY = Validation.buildDefaultValidatorFactory();
    private static final Validator VALIDATOR = FACTORY.getValidator();

    @AfterAll
    static void closeFactory() {
        FACTORY.close();
    }

    /** 不在原始名称上加 Size，避免误拒绝 trim 后刚好 128 字符的合法名称。 */
    @Test
    void acceptsBoundaryNameAndZeroValues() {
        // Arrange
        ProductCreateRequest request = valid();
        request.setName(" " + "名".repeat(128) + " ");
        // Act / Assert
        assertTrue(VALIDATOR.validate(request).isEmpty());
    }

    /** List 非空并不足够：元素 null 和元素内部的非法字段都要真正进入校验。 */
    @ParameterizedTest
    @ValueSource(strings = {"nullSku", "nullPrice", "negativePrice", "nullStock", "negativeStock", "longSpec", "category"})
    void checksNestedSkuConstraints(String scenario) {
        // Arrange
        ProductCreateRequest request = valid();
        SkuRequest sku = request.getSkus().get(0);
        switch (scenario) {
            case "nullSku" -> request.setSkus(Arrays.asList((SkuRequest) null));
            case "nullPrice" -> sku.setPrice(null);
            case "negativePrice" -> sku.setPrice(-1L);
            case "nullStock" -> sku.setStock(null);
            case "negativeStock" -> sku.setStock(-1);
            case "longSpec" -> sku.setSpec("规".repeat(129));
            case "category" -> request.setCategoryId(0L);
            default -> throw new AssertionError("测试场景错误");
        }
        // Act / Assert
        assertFalse(VALIDATOR.validate(request).isEmpty());
    }

    private ProductCreateRequest valid() {
        ProductCreateRequest request = new ProductCreateRequest();
        request.setName("商品");
        request.setCategoryId(30L);
        SkuRequest sku = new SkuRequest();
        sku.setPrice(0L);
        sku.setStock(0);
        request.setSkus(List.of(sku));
        return request;
    }
}
