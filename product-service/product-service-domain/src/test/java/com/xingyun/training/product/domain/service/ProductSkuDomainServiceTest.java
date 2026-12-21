package com.xingyun.training.product.domain.service;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import com.xingyun.training.product.domain.aggregate.product.valueobject.Stock;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 内部SKU查询与扣减的纯领域规则；不启动Spring、数据库或用户服务。
 * 测试通过只说明快照/前置规则正确，不能代替真实条件更新和并发防超卖验收。
 *
 * @author 训练项目组
 * @date 2026-12-21
 */
class ProductSkuDomainServiceTest {

    /** 所有商品状态、SKU状态和库存边界组合，验证查询与扣减不能共用同一个布尔门槛。 */
    @ParameterizedTest(name = "{0} / {1} / stock={2}")
    @MethodSource("saleStates")
    void distinguishesQuerySellabilityFromDeductionPrerequisites(
            ProductStatus productStatus, CommonStatus skuStatus, int stock) {
        // Arrange：商品主表不装载类目、模板、归属或其他SKU，避免引入额外业务依赖。
        Product product = product(productStatus);
        Sku sku = sku(skuStatus, stock);
        boolean enabledForDeduction = productStatus == ProductStatus.ON && skuStatus == CommonStatus.ENABLED;
        Stock originalStock = sku.getStock();

        // Act / Assert：零库存可正常查询为false；上架且启用仍交条件UPDATE最终判定余量。
        assertEquals(enabledForDeduction && stock > 0, ProductDomainService.isSkuSellable(product, sku));
        if (enabledForDeduction) {
            assertDoesNotThrow(() -> ProductDomainService.assertStockDeductible(product, sku, 1));
        } else {
            assertCode(ErrorCode.FORBIDDEN,
                    () -> ProductDomainService.assertStockDeductible(product, sku, 1));
        }
        assertEquals(productStatus, product.getStatus());
        assertEquals(skuStatus, sku.getStatus());
        assertSame(originalStock, sku.getStock());
    }

    private static Stream<Arguments> saleStates() {
        return Stream.of(ProductStatus.values()).flatMap(productStatus ->
                Stream.of(CommonStatus.values()).flatMap(skuStatus ->
                        Stream.of(0, 1, Integer.MAX_VALUE)
                                .map(stock -> Arguments.of(productStatus, skuStatus, stock))));
    }

    /** null、零和负数先报400；即使未加载商品和SKU，也不能把非法数量解释为不存在。 */
    @ParameterizedTest
    @NullSource
    @ValueSource(ints = {0, -1, Integer.MIN_VALUE})
    void rejectsInvalidQuantityBeforeInspectingStoredObjects(Integer quantity) {
        assertCode(ErrorCode.PARAM_ERROR,
                () -> ProductDomainService.assertStockDeductible(null, null, quantity));
    }

    /** 合法正数量不作额外限额；即使大于当前快照，也由数据库原子条件判断，不在内存写库存。 */
    @ParameterizedTest
    @ValueSource(ints = {1, 2, Integer.MAX_VALUE})
    void leavesQuantityAvailabilityToAtomicUpdate(int quantity) {
        Product product = product(ProductStatus.ON);
        Sku sku = sku(CommonStatus.ENABLED, 1);
        Stock originalStock = sku.getStock();

        assertDoesNotThrow(() -> ProductDomainService.assertStockDeductible(product, sku, quantity));

        assertEquals(1, sku.getStock().getValue());
        assertSame(originalStock, sku.getStock());
        assertEquals(2000L, sku.getUpdatedAt());
    }

    /** 找不到SKU明确4201；两个入口均先区分SKU不存在，不伪造false或成功。 */
    @Test
    void reportsMissingSkuForQueryAndDeduction() {
        assertCode(ErrorCode.SKU_NOT_FOUND, () -> ProductDomainService.isSkuSellable(null, null));
        assertCode(ErrorCode.SKU_NOT_FOUND,
                () -> ProductDomainService.assertStockDeductible(null, null, 1));
    }

    /** 缺失所属商品、非法编号、错关联及缺必需字段均500；即使草稿/禁用也不能掩盖坏数据。 */
    @ParameterizedTest(name = "{0} / product={1}")
    @MethodSource("brokenSnapshots")
    void rejectsBrokenPersistedRelationshipsInsteadOfReturningFalse(String mode, ProductStatus status) {
        // Arrange：通过setter模拟不完整的存储或装配数据；不反射破坏不可变Price/Stock。
        Product product = product(status);
        Sku sku = sku(CommonStatus.DISABLED, 0);
        switch (mode) {
            case "missing-product" -> product = null;
            case "missing-product-id" -> product.setId(null);
            case "zero-product-id" -> product.setId(0L);
            case "negative-product-id" -> product.setId(-1L);
            case "missing-product-status" -> product.setStatus(null);
            case "missing-sku-id" -> sku.setId(null);
            case "zero-sku-id" -> sku.setId(0L);
            case "negative-sku-id" -> sku.setId(-1L);
            case "missing-owner-product-id" -> sku.setProductId(null);
            case "zero-owner-product-id" -> sku.setProductId(0L);
            case "negative-owner-product-id" -> sku.setProductId(-1L);
            case "wrong-product" -> sku.setProductId(999L);
            case "missing-sku-status" -> sku.setStatus(null);
            case "missing-price" -> sku.setPrice(null);
            case "missing-stock" -> sku.setStock(null);
            default -> throw new AssertionError(mode);
        }
        Product inputProduct = product;

        // Act / Assert：状态短路不能让损坏关系悄悄变成正常不可售或403。
        assertCode(ErrorCode.INTERNAL_ERROR, () -> ProductDomainService.isSkuSellable(inputProduct, sku));
        assertCode(ErrorCode.INTERNAL_ERROR,
                () -> ProductDomainService.assertStockDeductible(inputProduct, sku, 1));
        if (mode.equals("missing-sku-status")) {
            assertNull(sku.getStatus());
        } else {
            assertEquals(CommonStatus.DISABLED, sku.getStatus());
        }
        assertEquals(2000L, sku.getUpdatedAt());
        if (product != null) {
            assertEquals(2000L, product.getUpdatedAt());
        }
    }

    private static Stream<Arguments> brokenSnapshots() {
        return Stream.of("missing-product", "missing-product-id", "zero-product-id", "negative-product-id",
                        "missing-product-status", "missing-sku-id", "zero-sku-id", "negative-sku-id",
                        "missing-owner-product-id", "zero-owner-product-id", "negative-owner-product-id",
                        "wrong-product", "missing-sku-status", "missing-price", "missing-stock")
                .flatMap(mode -> Stream.of(ProductStatus.ON, ProductStatus.DRAFT)
                        .map(status -> Arguments.of(mode, status)));
    }

    /** 成功/拒绝均不改快照；零价格合法，关联按Long值相等判断，且不需要完整聚合数据。 */
    @Test
    void preservesAllFieldsReferencesAndAcceptsLargeEqualProductIds() {
        Product product = product(ProductStatus.ON);
        Product expectedProduct = product(ProductStatus.ON);
        Sku sku = sku(CommonStatus.ENABLED, 7);
        Sku expectedSku = sku(CommonStatus.ENABLED, 7);
        product.setId(Long.valueOf("10000"));
        expectedProduct.setId(10000L);
        sku.setProductId(Long.valueOf("10000"));
        expectedSku.setProductId(10000L);
        Map<String, String> attributes = Map.of("额外属性", "保留");
        List<Sku> unrelatedSkus = List.of();
        product.setAttributes(attributes);
        expectedProduct.setAttributes(attributes);
        product.setSkus(unrelatedSkus);
        expectedProduct.setSkus(unrelatedSkus);
        Stock stock = sku.getStock();

        assertTrue(ProductDomainService.isSkuSellable(product, sku));
        assertDoesNotThrow(() -> ProductDomainService.assertStockDeductible(product, sku, 7));
        assertCode(ErrorCode.PARAM_ERROR,
                () -> ProductDomainService.assertStockDeductible(product, sku, 0));

        assertEquals(expectedProduct, product);
        assertEquals(expectedSku, sku);
        assertSame(attributes, product.getAttributes());
        assertSame(unrelatedSkus, product.getSkus());
        assertSame(stock, sku.getStock());
        assertEquals(0L, sku.getPrice().getValue());
    }

    /** 只构造本用例需要的主表快照，不伪造类目/卖家上下文或预加载完整规格。 */
    private Product product(ProductStatus status) {
        Product product = new Product();
        product.setId(10L);
        product.setName("T恤");
        product.setStatus(status);
        product.setCreatedAt(1000L);
        product.setUpdatedAt(2000L);
        product.setVersion(3);
        return product;
    }

    /** 带持久化编号的SKU；规格文本原样保留，不增加解析或可选值成员限制。 */
    private Sku sku(CommonStatus status, int stock) {
        Sku sku = ProductDomainService.createSku("红色 / L", 0L, stock, status.getCode());
        sku.setId(20L);
        sku.setProductId(10L);
        sku.setCreatedAt(1000L);
        sku.setUpdatedAt(2000L);
        sku.setVersion(4);
        return sku;
    }

    /** 精确断言本域业务码，不用仅仅抛了异常来代替语义验证。 */
    private void assertCode(ErrorCode expected, Runnable action) {
        BizException exception = assertThrows(BizException.class, action::run);
        assertEquals(expected.getCode(), exception.getCode());
    }
}
