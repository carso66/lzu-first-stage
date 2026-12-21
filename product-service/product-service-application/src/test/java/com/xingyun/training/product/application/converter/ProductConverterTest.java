package com.xingyun.training.product.application.converter;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.client.response.SkuResponse;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.domain.dto.SkuDTO;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import com.xingyun.training.product.domain.service.ProductDomainService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 真实静态 MapStruct 转换和 JSON 字段形状，不 Mock 转换器。
 *
 * @author 训练项目组
 * @date 2026-12-21
 */
class ProductConverterTest {
    /** 内部响应独立扩两字段，金额/库存保持最大整数值，商品内嵌SKU仍保持原六字段。 */
    @Test
    void convertsInternalSkuContractWithoutChangingEmbeddedSkuShape() {
        Sku sku = product(ProductStatus.OFF).getSkus().get(1);
        SkuResponse response = ProductConverter.INSTANCE.toSkuResponse(sku, ProductStatus.OFF, false);
        assertEquals(sku.getId(), response.getId());
        assertEquals(sku.getProductId(), response.getProductId());
        assertEquals(sku.getSpec(), response.getSpec());
        assertEquals(Long.MAX_VALUE, response.getPrice());
        assertEquals(Integer.MAX_VALUE, response.getStock());
        assertEquals(0, response.getStatus());
        assertEquals("OFF", response.getProductStatus());
        assertEquals(false, response.isSellable());
        JsonNode tree = new ObjectMapper().valueToTree(response);
        Set<String> fields = new HashSet<>();
        tree.fieldNames().forEachRemaining(fields::add);
        assertEquals(Set.of("id", "productId", "spec", "price", "stock", "status", "productStatus", "sellable"),
                fields);
        assertTrue(tree.path("sellable").isBoolean());
        assertTrue(tree.path("price").isIntegralNumber());
    }

    /** 商品全部状态均保留完整规格，不把商品 ON/OFF 误当成 SKU 自身状态。 */
    @ParameterizedTest
    @EnumSource(ProductStatus.class)
    void convertsEveryFieldAndPreservesAllSkuStates(ProductStatus status) {
        // Arrange
        Product product = product(status);
        // Act
        ProductResponse response = ProductConverter.INSTANCE.toResponse(product);
        // Assert
        assertEquals(70L, response.getId());
        assertEquals("商品", response.getName());
        assertEquals(30L, response.getCategoryId());
        assertEquals(status.name(), response.getStatus());
        assertEquals(product.getAttributes(), response.getAttributes());
        assertEquals(2, response.getSkus().size());
        SkuDTO enabled = response.getSkus().get(0);
        assertEquals(80L, enabled.getId());
        assertEquals(70L, enabled.getProductId());
        assertNull(enabled.getSpec());
        assertEquals(0L, enabled.getPrice());
        assertEquals(0, enabled.getStock());
        assertEquals(1, enabled.getStatus());
        SkuDTO disabled = response.getSkus().get(1);
        assertEquals(81L, disabled.getId());
        assertEquals(70L, disabled.getProductId());
        assertEquals(" 禁用规格 ", disabled.getSpec());
        assertEquals(Long.MAX_VALUE, disabled.getPrice());
        assertEquals(Integer.MAX_VALUE, disabled.getStock());
        assertEquals(0, disabled.getStatus());
    }

    /** 转换后更改 DTO 不影响原聚合，防止共享集合或内部实体。 */
    @Test
    void copiesAttributesListsAndSkuObjects() {
        // Arrange
        Product product = product(ProductStatus.DRAFT);
        ProductResponse response = ProductConverter.INSTANCE.toResponse(product);
        // Act
        response.getAttributes().put("面料", "麻");
        response.getSkus().get(0).setStock(999);
        response.getSkus().clear();
        // Assert
        assertEquals("棉", product.getAttributes().get("面料"));
        assertEquals(2, product.getSkus().size());
        assertEquals(0, product.getSkus().get(0).getStock().getValue());
        assertNotSame(product.getAttributes(), response.getAttributes());
    }

    /** 内嵌类型换成名词 DTO，已有 JSON 字段不改名，不偷偷扩充归属或审计字段。 */
    @Test
    void keepsExistingJsonShapeAndIntegerAmounts() {
        // Arrange
        ObjectMapper json = new ObjectMapper();
        // Act
        JsonNode tree = json.valueToTree(ProductConverter.INSTANCE.toResponse(product(ProductStatus.DRAFT)));
        // Assert
        Set<String> productFields = new HashSet<>();
        tree.fieldNames().forEachRemaining(productFields::add);
        assertEquals(Set.of("id", "name", "categoryId", "status", "attributes", "skus"), productFields);
        Set<String> skuFields = new HashSet<>();
        tree.get("skus").get(0).fieldNames().forEachRemaining(skuFields::add);
        assertEquals(Set.of("id", "productId", "spec", "price", "stock", "status"), skuFields);
        assertTrue(tree.get("skus").get(1).get("price").isIntegralNumber());
        assertEquals(Long.MAX_VALUE, tree.get("skus").get(1).get("price").longValue());
    }

    /** null 对象仍是 null，空集合仍为空，转换器不负责制造业务记录。 */
    @Test
    void preservesNullAndEmptyConversionContracts() {
        // Arrange
        Product product = product(ProductStatus.DRAFT);
        product.setSkus(List.of());
        // Act / Assert
        assertNull(ProductConverter.INSTANCE.toResponse(null));
        assertNull(ProductConverter.INSTANCE.toSkuDTO(null));
        assertNull(ProductConverter.INSTANCE.toSkuDTOs(null));
        assertTrue(ProductConverter.INSTANCE.toSkuDTOs(List.of()).isEmpty());
        assertTrue(ProductConverter.INSTANCE.toResponse(product).getSkus().isEmpty());
        assertEquals(Arrays.asList((SkuDTO) null), ProductConverter.INSTANCE.toSkuDTOs(Arrays.asList((Sku) null)));
    }

    /** 非法内部领域状态或值对象不能转换成看似合法的响应默认值。 */
    @ParameterizedTest
    @ValueSource(strings = {"productStatus", "skuStatus", "price", "stock"})
    void rejectsIncompleteDomainData(String field) {
        // Arrange
        Product product = product(ProductStatus.DRAFT);
        switch (field) {
            case "productStatus" -> product.setStatus(null);
            case "skuStatus" -> product.getSkus().get(0).setStatus(null);
            case "price" -> product.getSkus().get(0).setPrice(null);
            case "stock" -> product.getSkus().get(0).setStock(null);
            default -> throw new AssertionError("测试字段错误");
        }
        // Act
        BizException error = assertThrows(BizException.class, () -> ProductConverter.INSTANCE.toResponse(product));
        // Assert
        assertEquals(ErrorCode.INTERNAL_ERROR.getCode(), error.getCode());
    }

    private Product product(ProductStatus status) {
        Product product = new Product();
        product.setId(70L);
        product.setName("商品");
        product.setCategoryId(30L);
        product.setSellerId(200L);
        product.setStatus(status);
        Map<String, String> attributes = new HashMap<>();
        attributes.put("面料", "棉");
        attributes.put("选填", null);
        product.setAttributes(attributes);
        Sku enabled = ProductDomainService.createSku(null, 0L, 0, 1);
        enabled.setId(80L);
        enabled.setProductId(70L);
        Sku disabled = ProductDomainService.createSku(" 禁用规格 ", Long.MAX_VALUE, Integer.MAX_VALUE, 0);
        disabled.setId(81L);
        disabled.setProductId(70L);
        product.setSkus(new ArrayList<>(List.of(enabled, disabled)));
        return product;
    }
}
