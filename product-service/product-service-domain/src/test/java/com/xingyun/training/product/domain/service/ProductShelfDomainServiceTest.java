package com.xingyun.training.product.domain.service;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.ability.user.SellerIdentity;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 上下架纯领域测试：不启动Spring、数据库或用户服务，不手工伪造登录上下文。
 *
 * @author 训练项目组
 * @date 2026-12-21
 */
class ProductShelfDomainServiceTest {
    /** 账号10与卖家200故意不同，归属只能比较sellerId。 */
    private static final SellerIdentity SELLER = SellerIdentity.of(10L, 200L);

    /** 三种已有状态均可上架；完整保留商品、全部SKU及其持久化元数据。 */
    @ParameterizedTest
    @EnumSource(ProductStatus.class)
    void onShelfChangesOnlyStatusAfterRecheckingAllRules(ProductStatus initial) {
        Product product = product(initial);
        Product expected = product(ProductStatus.ON);
        Map<String, String> originalAttributes = product.getAttributes();
        List<Sku> originalSkus = product.getSkus();
        Sku originalFirstSku = originalSkus.getFirst();

        boolean changed = ProductDomainService.onShelf(product, SELLER, category(), templates());

        assertEquals(initial != ProductStatus.ON, changed);
        assertEquals(expected, product);
        assertSame(originalAttributes, product.getAttributes());
        assertSame(originalSkus, product.getSkus());
        assertSame(originalFirstSku, product.getSkus().getFirst());
        assertEquals(0L, product.getSkus().getFirst().getPrice().getValue());
        assertEquals(0, product.getSkus().getFirst().getStock().getValue());
        assertEquals(CommonStatus.DISABLED, product.getSkus().get(1).getStatus());
    }

    /** 下架不依赖上架前置数据；草稿可下架，已OFF时返回false供调用方跳过写库。 */
    @ParameterizedTest
    @EnumSource(ProductStatus.class)
    void offShelfNeedsOnlyOwnedProductAndChangesOnlyStatus(ProductStatus initial) {
        Product product = product(initial);
        Product expected = product(ProductStatus.OFF);
        product.setAttributes(null);
        product.setSkus(null);
        expected.setAttributes(null);
        expected.setSkus(null);

        boolean changed = ProductDomainService.offShelf(product, SELLER);

        assertEquals(initial != ProductStatus.OFF, changed);
        assertEquals(expected, product);
    }

    /** 每一条失败规则在DRAFT/ON/OFF下都验证，尤其防止已ON时提前返回绕过复检。 */
    @ParameterizedTest(name = "{0} / {1} -> {2}")
    @MethodSource("invalidSaleInputs")
    void failedOnShelfPreservesOriginalState(ProductStatus initial, String mode, ErrorCode expected) {
        Product product = product(initial);
        Category category = category();
        List<AttributeTemplate> templates = templates();
        switch (mode) {
            case "missing-category" -> category = null;
            case "disabled-category" -> category.setStatus(CommonStatus.DISABLED);
            case "wrong-category" -> category.setId(999L);
            case "null-templates" -> templates = null;
            case "wrong-template-category" -> templates.getFirst().setCategoryId(999L);
            case "missing-required" -> product.setAttributes(null);
            case "blank-required" -> product.getAttributes().put("面料", " \t\n ");
            case "null-skus" -> product.setSkus(null);
            case "empty-skus" -> product.setSkus(List.of());
            case "null-sku-member" -> product.getSkus().add(null);
            case "all-disabled" -> product.getSkus().getFirst().setStatus(CommonStatus.DISABLED);
            // 禁用成员仍不丢弃；不能只找到一个启用规格就提前停止检查。
            case "disabled-missing-price" -> product.getSkus().get(1).setPrice(null);
            case "disabled-missing-stock" -> product.getSkus().get(1).setStock(null);
            case "null-stored-sku-status" -> product.getSkus().getFirst().setStatus(null);
            case "foreign-sku" -> product.getSkus().get(1).setProductId(999L);
            case "oversized-spec" -> product.getSkus().get(1).setSpec("规".repeat(129));
            default -> throw new AssertionError(mode);
        }
        Category inputCategory = category;
        List<AttributeTemplate> inputTemplates = templates;

        BizException error = assertThrows(BizException.class,
                () -> ProductDomainService.onShelf(product, SELLER, inputCategory, inputTemplates));

        assertEquals(expected.getCode(), error.getCode());
        assertEquals(initial, product.getStatus());
        assertEquals(2000L, product.getUpdatedAt());
        assertEquals(3, product.getVersion());
    }

    /** null与非法归属不能被当成本人；两个方向都先拦权限，不修改商品。 */
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void rejectsMissingSellerAndOtherSellerEvenWhenAccountMatchesOwner(boolean onShelf) {
        Product product = product(ProductStatus.ON);
        assertError(ErrorCode.FORBIDDEN, product, null, onShelf);
        // 该账号编号等于商品sellerId，但真正sellerId不同，仍然没有管理权限。
        assertError(ErrorCode.FORBIDDEN, product, SellerIdentity.of(200L, 900L), onShelf);
        assertEquals(ProductStatus.ON, product.getStatus());
        assertEquals(2000L, product.getUpdatedAt());
    }

    /** 有效身份下商品不存在，两个方向统一报商品不存在，不伪造成功状态。 */
    @Test
    void rejectsMissingProductForBothOperations() {
        assertError(ErrorCode.PRODUCT_NOT_FOUND, null, SELLER, true);
        assertError(ErrorCode.PRODUCT_NOT_FOUND, null, SELLER, false);
    }

    /** 归属检查可先于跨聚合加载执行，不依赖类目、模板、SKU或商品状态。 */
    @Test
    void ownershipCheckUsesSellerIdWithoutRequiringSalePrerequisites() {
        Product product = product(ProductStatus.OFF);
        product.setAttributes(null);
        product.setSkus(null);
        product.setStatus(null);
        assertDoesNotThrow(() -> ProductDomainService.assertOwnedBy(product, SELLER));
        assertNull(product.getStatus());
    }

    /** 未知存储状态不通过上下架被悄悄修复；归属正确也必须明确失败。 */
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void rejectsMissingStoredProductStatus(boolean onShelf) {
        Product product = product(null);
        assertError(ErrorCode.INTERNAL_ERROR, product, SELLER, onShelf);
        assertNull(product.getStatus());
        assertEquals(2000L, product.getUpdatedAt());
    }

    /** 已加载对象缺失持久化标识属内部违约，不将新建/坏快照用于管理操作。 */
    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {0L, -1L})
    void rejectsInvalidStoredIdentityBeforeStateChange(Long invalid) {
        Product product = product(ProductStatus.DRAFT);
        product.setId(invalid);
        assertError(ErrorCode.INTERNAL_ERROR, product, SELLER, true);
        assertError(ErrorCode.INTERNAL_ERROR, product, SELLER, false);
        product.setId(100L);
        product.setSellerId(invalid);
        assertError(ErrorCode.INTERNAL_ERROR, product, SELLER, true);
        assertError(ErrorCode.INTERNAL_ERROR, product, SELLER, false);
        assertEquals(ProductStatus.DRAFT, product.getStatus());
    }

    /** 没有直接模板时允许空属性；不引入父模板、选项成员或规格描述解析规则。 */
    @Test
    void acceptsEmptyAttributesWithoutTemplatesAndOptionalSpecBoundary() {
        Product product = product(ProductStatus.DRAFT);
        product.setAttributes(null);
        product.getSkus().getFirst().setSpec(null);
        product.getSkus().get(1).setSpec("规".repeat(128));
        assertTrue(ProductDomainService.onShelf(product, SELLER, category(), List.of()));
        assertEquals(ProductStatus.ON, product.getStatus());
        assertNull(product.getAttributes());
        assertNull(product.getSkus().getFirst().getSpec());
        assertEquals(128, product.getSkus().get(1).getSpec().length());
    }

    /** 使用同一组失败输入覆盖三个已有状态，减少重复测试代码。 */
    private static Stream<Arguments> invalidSaleInputs() {
        Map<String, ErrorCode> cases = Map.ofEntries(
                Map.entry("missing-category", ErrorCode.CATEGORY_NOT_FOUND),
                Map.entry("disabled-category", ErrorCode.FORBIDDEN),
                Map.entry("wrong-category", ErrorCode.INTERNAL_ERROR),
                Map.entry("null-templates", ErrorCode.INTERNAL_ERROR),
                Map.entry("wrong-template-category", ErrorCode.INTERNAL_ERROR),
                Map.entry("missing-required", ErrorCode.ATTRIBUTE_REQUIRED),
                Map.entry("blank-required", ErrorCode.ATTRIBUTE_REQUIRED),
                Map.entry("null-skus", ErrorCode.PARAM_ERROR),
                Map.entry("empty-skus", ErrorCode.PARAM_ERROR),
                Map.entry("null-sku-member", ErrorCode.PARAM_ERROR),
                Map.entry("all-disabled", ErrorCode.PARAM_ERROR),
                Map.entry("disabled-missing-price", ErrorCode.PARAM_ERROR),
                Map.entry("disabled-missing-stock", ErrorCode.PARAM_ERROR),
                Map.entry("null-stored-sku-status", ErrorCode.PARAM_ERROR),
                Map.entry("foreign-sku", ErrorCode.INTERNAL_ERROR),
                Map.entry("oversized-spec", ErrorCode.PARAM_ERROR));
        return Arrays.stream(ProductStatus.values()).flatMap(status -> cases.entrySet().stream()
                .map(entry -> Arguments.of(status, entry.getKey(), entry.getValue())));
    }

    /** 统一断言错误码，方法返回false只能代表合法重复操作，错误必须抛异常。 */
    private void assertError(ErrorCode code, Product product, SellerIdentity seller, boolean onShelf) {
        BizException error = assertThrows(BizException.class, () -> {
            if (onShelf) {
                ProductDomainService.onShelf(product, seller, category(), templates());
            } else {
                ProductDomainService.offShelf(product, seller);
            }
        });
        assertEquals(code.getCode(), error.getCode());
    }

    /** 已持久化完整快照；刻意保留空格、选项外属性值和禁用规格，证明上架不会重建商品。 */
    private Product product(ProductStatus status) {
        Product product = new Product();
        product.setId(100L);
        product.setName(" 已有商品 ");
        product.setCategoryId(30L);
        product.setSellerId(200L);
        product.setStatus(status);
        product.setAttributes(new HashMap<>(Map.of("面料", "自由填写", "额外属性", "保留")));
        product.setSkus(new ArrayList<>(List.of(sku(1001L, 0L, 0, 1),
                sku(1002L, Long.MAX_VALUE, Integer.MAX_VALUE, 0))));
        product.setCreatedAt(1000L);
        product.setUpdatedAt(2000L);
        product.setVersion(3);
        return product;
    }

    private Sku sku(Long id, Long price, Integer stock, Integer status) {
        Sku sku = ProductDomainService.createSku(" 红/M ", price, stock, status);
        sku.setId(id);
        sku.setProductId(100L);
        sku.setCreatedAt(1100L);
        sku.setUpdatedAt(2100L);
        sku.setVersion(4);
        return sku;
    }

    private Category category() {
        Category category = CategoryDomainService.create("上衣", null, 0);
        category.setId(30L);
        return category;
    }

    private List<AttributeTemplate> templates() {
        AttributeTemplate template = new AttributeTemplate();
        template.setId(300L);
        template.setCategoryId(30L);
        template.setName("面料");
        template.setRequired(true);
        template.setOptions(List.of("棉", "麻"));
        return List.of(template);
    }
}
