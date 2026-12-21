package com.xingyun.training.product.server;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.api.PageResult;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.ability.user.SellerIdentity;
import com.xingyun.training.product.domain.aggregate.category.repository.CategoryRepository;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.repository.ProductRepository;
import com.xingyun.training.product.domain.aggregate.product.repository.SkuRepository;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import com.xingyun.training.product.domain.model.BaseEntity;
import com.xingyun.training.product.domain.service.CategoryDomainService;
import com.xingyun.training.product.domain.service.ProductDomainService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 隔离 H2 中运行真实 Mapper/仓储/转换器，不依赖现有数据库或运行中的用户服务。
 * 测试事务只用来隔离数据，不冒充未来发布 Cmd 的多表事务回滚验收。
 *
 * @author 训练项目组
 * @date 2026-12-21
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:w2_product_persistence_test;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE",
        "spring.cloud.nacos.discovery.enabled=false",
        "spring.cloud.nacos.config.enabled=false"
})
@Transactional
class ProductPersistenceIntegrationTest {
    /** 测试只在已加载身份结果之下验证存储，不伪装进行了远程有效卖家验证。 */
    private static final SellerIdentity SELLER = SellerIdentity.of(10L, 200L);
    @Autowired
    private ProductRepository products;
    @Autowired
    private SkuRepository skus;
    @Autowired
    private CategoryRepository categories;
    @Autowired
    private JdbcTemplate jdbc;
    private Category category;

    @BeforeEach
    void setUp() {
        category = categories.save(CategoryDomainService.create("测试类目", null, 0));
    }

    /** 主表只写主表；完整 SKU 将在下一块由领域门面统一保存和组合。 */
    @Test
    void persistsMainFieldsAndRealSellerWithoutImplicitSkuWrites() {
        // Arrange
        Map<String, String> attributes = new HashMap<>();
        attributes.put("引\"号", "中文\\换\n行");
        attributes.put("选填", null);
        Product product = ProductDomainService.create(" 纯棉T恤 ", category, SELLER, attributes,
                List.of(ProductDomainService.createSku(null, 0L, 0, 1)), List.of());
        long before = System.currentTimeMillis();
        // Act
        Product saved = products.save(product);
        Product loaded = products.findById(saved.getId()).orElseThrow();
        // Assert
        assertSame(product, saved);
        assertTrue(saved.getId() > 0);
        assertEquals("纯棉T恤", loaded.getName());
        assertEquals(category.getId(), loaded.getCategoryId());
        assertEquals(200L, loaded.getSellerId());
        assertEquals(ProductStatus.DRAFT, loaded.getStatus());
        assertEquals(attributes, loaded.getAttributes());
        assertEquals(saved.getCreatedAt(), loaded.getCreatedAt());
        assertEquals(saved.getUpdatedAt(), loaded.getUpdatedAt());
        assertTrue(saved.getCreatedAt() >= before && saved.getCreatedAt() <= System.currentTimeMillis());
        assertEquals(saved.getCreatedAt(), saved.getUpdatedAt());
        assertEquals(BaseEntity.INITIAL_VERSION, loaded.getVersion());
        assertTrue(loaded.getSkus().isEmpty());
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM sku", Integer.class));
        assertNull(product.getSkus().get(0).getProductId());
        assertEquals(200L, jdbc.queryForObject("SELECT seller_id FROM product WHERE id=?", Long.class, saved.getId()));
        assertEquals(attributes, products.page(1, 10, null, null, null).getList().get(0).getAttributes());
    }

    /** 保存多条 SKU 并交错其他商品，验证精确 productId、全部状态和稳定顺序。 */
    @Test
    void persistsAndListsAllSkusForExactProductInIdOrder() {
        // Arrange
        Product firstProduct = saveProduct("商品一");
        Product otherProduct = saveProduct("商品二");
        Sku first = saveSku(firstProduct, null, 0L, 0, 1);
        saveSku(otherProduct, "其他商品规格", 1L, 1, 1);
        Sku disabled = saveSku(firstProduct, " 禁用规格 ", Long.MAX_VALUE, Integer.MAX_VALUE, 0);
        // Act
        List<Sku> result = skus.findByProductId(firstProduct.getId());
        // Assert
        assertEquals(List.of(first, disabled), result);
        assertEquals(first, skus.findById(first.getId()).orElseThrow());
        assertEquals(disabled, skus.findById(disabled.getId()).orElseThrow());
        assertEquals(first.getCreatedAt(), first.getUpdatedAt());
        assertNotNull(first.getCreatedAt());
        assertEquals(BaseEntity.INITIAL_VERSION, first.getVersion());
        assertEquals(0L, jdbc.queryForObject("SELECT price FROM sku WHERE id=?", Long.class, first.getId()));
        assertEquals(Long.MAX_VALUE, jdbc.queryForObject("SELECT price FROM sku WHERE id=?", Long.class, disabled.getId()));
        assertEquals(Integer.MAX_VALUE, jdbc.queryForObject("SELECT stock FROM sku WHERE id=?", Integer.class, disabled.getId()));
        assertEquals(0, jdbc.queryForObject("SELECT status FROM sku WHERE id=?", Integer.class, disabled.getId()));
    }

    /** 没有记录必须是明确空结果，不能制造默认商品/规格。 */
    @Test
    void returnsEmptyOptionalListsAndPages() {
        // Arrange / Act
        PageResult<Product> page = products.page(1, 10, null, null, null);
        // Assert
        assertTrue(products.findById(Long.MAX_VALUE).isEmpty());
        assertTrue(skus.findById(Long.MAX_VALUE).isEmpty());
        assertTrue(skus.findByProductId(Long.MAX_VALUE).isEmpty());
        assertTrue(page.getList().isEmpty());
        assertEquals(0, page.getTotal());
        assertEquals(1, page.getPage());
        assertEquals(10, page.getSize());
    }

    /** 实际 LIMIT/count，不是查询全量后在 Java 切片；末页外仍保留正确 total。 */
    @Test
    void usesDatabasePaginationWithKeywordStatusAndStableOrder() {
        // Arrange
        Product first = saveProduct("棉上衣一");
        Product second = saveProduct("棉上衣二");
        Product third = saveProduct("棉上衣三");
        saveProduct("数码产品");
        products.updateStatus(second.getId(), ProductStatus.ON);
        // Act
        PageResult<Product> firstPage = products.page(1, 2, " 棉上衣 ", null, null);
        PageResult<Product> secondPage = products.page(2, 2, "棉上衣", null, null);
        PageResult<Product> beyond = products.page(3, 2, "棉上衣", null, null);
        PageResult<Product> filtered = products.page(1, 10, "棉上衣", ProductStatus.ON, null);
        // Assert
        assertEquals(List.of(third.getId(), second.getId()), ids(firstPage));
        assertEquals(List.of(first.getId()), ids(secondPage));
        assertEquals(3, firstPage.getTotal());
        assertEquals(3, secondPage.getTotal());
        assertEquals(2, secondPage.getPage());
        assertEquals(2, secondPage.getSize());
        assertTrue(beyond.getList().isEmpty());
        assertEquals(3, beyond.getTotal());
        assertEquals(List.of(second.getId()), ids(filtered));
        assertEquals(1, filtered.getTotal());
        assertEquals(4, products.page(1, 10, "  ", null, null).getTotal());
        assertEquals(0, products.page(1, 10, "' OR 1=1 --", null, null).getTotal());
    }

    /** 状态更新只改指定列，不覆盖卖家、名称、属性、版本或规格库存。 */
    @Test
    void statusPatchPreservesAllUnrelatedColumns() {
        // Arrange
        Product product = saveProduct("商品");
        Sku sku = saveSku(product, "规格", 9900L, 5, 1);
        jdbc.update("UPDATE product SET updated_at=1 WHERE id=?", product.getId());
        Map<String, Object> before = productRow(product.getId());
        Map<String, Object> skuBefore = skuRow(sku.getId());
        // Act
        products.updateStatus(product.getId(), ProductStatus.OFF);
        // Assert
        Map<String, Object> after = productRow(product.getId());
        assertEquals("OFF", after.get("status"));
        assertTrue(((Number) after.get("updated_at")).longValue() > 1);
        before.remove("status");
        before.remove("updated_at");
        after.remove("status");
        after.remove("updated_at");
        assertEquals(before, after);
        assertEquals(skuBefore, skuRow(sku.getId()));
        assertCode(ErrorCode.PRODUCT_NOT_FOUND, () -> products.updateStatus(Long.MAX_VALUE, ProductStatus.ON));
    }

    /** SQL NULL 真正从数据库读为空属性对象，写入仍规范为 {}。 */
    @Test
    void readsSqlNullAsEmptyObjectAndWritesCanonicalEmptyJson() {
        // Arrange
        Product product = saveProduct("商品");
        assertEquals("{}", jdbc.queryForObject("SELECT attributes FROM product WHERE id=?", String.class, product.getId()));
        jdbc.update("UPDATE product SET attributes=NULL WHERE id=?", product.getId());
        // Act
        Product loaded = products.findById(product.getId()).orElseThrow();
        PageResult<Product> page = products.page(1, 10, null, null, null);
        // Assert
        assertTrue(loaded.getAttributes().isEmpty());
        assertTrue(page.getList().get(0).getAttributes().isEmpty());
    }

    /** 存储异常必须经真实仓储读取失败，不只测试 JSON helper。 */
    @ParameterizedTest
    @ValueSource(strings = {"", "null", "{", "[]", "{\"值\":1}", "{\"值\":true}", "{} {}",
            "{\"a\":\"x\",\"a\":\"y\"}"})
    void rejectsCorruptProductJsonOnFindAndPage(String json) {
        // Arrange
        Product product = saveProduct("商品");
        jdbc.update("UPDATE product SET attributes=? WHERE id=?", json, product.getId());
        // Act / Assert
        assertCode(ErrorCode.INTERNAL_ERROR, () -> products.findById(product.getId()));
        assertCode(ErrorCode.INTERNAL_ERROR, () -> products.page(1, 10, null, null, null));
    }

    /** 持久化状态不允许宽松补默认或大小写转换。 */
    @ParameterizedTest
    @ValueSource(strings = {"", "draft", "UNKNOWN"})
    void rejectsCorruptProductStatus(String status) {
        // Arrange
        Product product = saveProduct("商品");
        jdbc.update("UPDATE product SET status=? WHERE id=?", status, product.getId());
        // Act / Assert
        assertCode(ErrorCode.INTERNAL_ERROR, () -> products.findById(product.getId()));
    }

    /** SKU 负价格、负库存、非 0/1 或 SQL NULL 状态都明确报内部数据异常。 */
    @ParameterizedTest
    @ValueSource(strings = {"price=-1", "stock=-1", "status=2", "status=NULL"})
    void rejectsCorruptSkuFieldsOnFindAndList(String fixedAssignment) {
        // Arrange：SQL 片段仅来自测试的固定白名单，不接受外部输入。
        Product product = saveProduct("商品");
        Sku sku = saveSku(product, null, 1L, 1, 1);
        jdbc.update("UPDATE sku SET " + fixedAssignment + " WHERE id=?", sku.getId());
        // Act / Assert
        assertCode(ErrorCode.INTERNAL_ERROR, () -> skus.findById(sku.getId()));
        assertCode(ErrorCode.INTERNAL_ERROR, () -> skus.findByProductId(product.getId()));
    }

    /** NOT NULL 的归属列没有虚假的默认卖家；绕过应用也不能省略它。 */
    @Test
    void databaseRequiresExplicitSellerOwnership() {
        // Arrange / Act / Assert
        assertThrows(DataIntegrityViolationException.class,
                () -> jdbc.update("INSERT INTO product(name,category_id,status) VALUES(?,?,'DRAFT')", "无归属", category.getId()));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM product", Integer.class));
    }

    /** 已保存对象再次 save 必须拒绝，不退化为整对象 update。 */
    @Test
    void rejectsSavingExistingRowsAgain() {
        // Arrange
        Product product = saveProduct("商品");
        Sku sku = saveSku(product, null, 1L, 1, 1);
        Map<String, Object> productBefore = productRow(product.getId());
        Map<String, Object> skuBefore = skuRow(sku.getId());
        // Act / Assert
        assertCode(ErrorCode.PARAM_ERROR, () -> products.save(product));
        assertCode(ErrorCode.PARAM_ERROR, () -> skus.save(sku));
        assertEquals(productBefore, productRow(product.getId()));
        assertEquals(skuBefore, skuRow(sku.getId()));
    }

    /** 真实条件 UPDATE 成功时只扣库存及更新时间；再次超量返回 false，不修改任何列。 */
    @Test
    void atomicallyDeductsOnlyWhenEnabledAndSufficient() {
        // Arrange：本测试只证明仓储语句，不替代后续可售/身份/下架锁用例。
        Product product = saveProduct("商品");
        products.updateStatus(product.getId(), ProductStatus.ON);
        Sku sku = saveSku(product, "规格", 9900L, 3, 1);
        jdbc.update("UPDATE sku SET updated_at=1 WHERE id=?", sku.getId());
        Map<String, Object> before = skuRow(sku.getId());
        // Act
        assertTrue(skus.deductStock(sku.getId(), 3));
        Map<String, Object> after = skuRow(sku.getId());
        // Assert
        assertEquals(0, ((Number) after.get("stock")).intValue());
        assertTrue(((Number) after.get("updated_at")).longValue() > 1);
        before.remove("stock");
        before.remove("updated_at");
        Map<String, Object> unchanged = new HashMap<>(after);
        unchanged.remove("stock");
        unchanged.remove("updated_at");
        assertEquals(before, unchanged);
        assertFalse(skus.deductStock(sku.getId(), 1));
        assertEquals(after, skuRow(sku.getId()));
        assertEquals(0, skus.findById(sku.getId()).orElseThrow().getStock().getValue());
    }

    /** 禁用、不足、不存在均零行，仓储不自作主张区分外部业务错误。 */
    @Test
    void doesNotDeductDisabledInsufficientOrMissingSku() {
        // Arrange
        Product product = saveProduct("商品");
        Sku disabled = saveSku(product, null, 1L, 5, 0);
        Sku insufficient = saveSku(product, null, 1L, 1, 1);
        Map<String, Object> disabledBefore = skuRow(disabled.getId());
        Map<String, Object> insufficientBefore = skuRow(insufficient.getId());
        // Act / Assert
        assertFalse(skus.deductStock(disabled.getId(), 1));
        assertFalse(skus.deductStock(insufficient.getId(), 2));
        assertFalse(skus.deductStock(Long.MAX_VALUE, 1));
        assertEquals(disabledBefore, skuRow(disabled.getId()));
        assertEquals(insufficientBefore, skuRow(insufficient.getId()));
    }

    private Product saveProduct(String name) {
        return products.save(ProductDomainService.create(name, category, SELLER, null,
                List.of(ProductDomainService.createSku(null, 1L, 1, 1)), List.of()));
    }

    private Sku saveSku(Product product, String spec, Long price, Integer stock, Integer status) {
        Sku sku = ProductDomainService.createSku(spec, price, stock, status);
        sku.setProductId(product.getId());
        return skus.save(sku);
    }

    private List<Long> ids(PageResult<Product> page) {
        return page.getList().stream().map(Product::getId).toList();
    }

    private Map<String, Object> productRow(Long id) {
        return jdbc.queryForMap("SELECT * FROM product WHERE id=?", id);
    }

    private Map<String, Object> skuRow(Long id) {
        return jdbc.queryForMap("SELECT * FROM sku WHERE id=?", id);
    }

    private void assertCode(ErrorCode code, Executable action) {
        assertEquals(code.getCode(), assertThrows(BizException.class, action).getCode());
    }
}
