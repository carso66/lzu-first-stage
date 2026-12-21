package com.xingyun.training.product.server;

import com.xingyun.training.product.application.facade.query.ProductQueryFacade;
import com.xingyun.training.product.application.security.CurrentSellerResolver;
import com.xingyun.training.product.client.request.ProductPageRequest;
import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.api.PageResult;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.ability.user.SellerIdentity;
import com.xingyun.training.product.domain.aggregate.attribute.repository.AttributeTemplateRepository;
import com.xingyun.training.product.domain.aggregate.category.repository.CategoryRepository;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.repository.ProductRepository;
import com.xingyun.training.product.domain.aggregate.product.repository.SkuRepository;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import com.xingyun.training.product.domain.service.AttributeTemplateDomainService;
import com.xingyun.training.product.domain.service.CategoryDomainService;
import com.xingyun.training.product.domain.service.ProductDomainService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.verifyNoInteractions;

/** 真实Query→领域门面→仓储→H2→MapStruct；不伪造分页HTTP、登录鉴权或真实双服务联调。 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:w2_product_page_application_test;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE",
        "spring.cloud.nacos.discovery.enabled=false",
        "spring.cloud.nacos.config.enabled=false"
})
// 复用上一块仅测试使用的SQL记录器，统计完整应用调用实际prepare的SELECT。
@Import(ProductPagePersistenceIntegrationTest.SqlCaptureConfiguration.class)
@Transactional
class ProductPageApplicationIntegrationTest {
    /** 身份仅用于仓储夹具；分页读取不能调用发布身份校验，也不依赖卖家在线。 */
    private static final SellerIdentity SELLER = SellerIdentity.of(10L, 200L);
    @Autowired private ProductQueryFacade query;
    @Autowired private ProductRepository products;
    @Autowired private SkuRepository skus;
    @Autowired private CategoryRepository categories;
    @Autowired private AttributeTemplateRepository templates;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private ProductPagePersistenceIntegrationTest.SqlRecorder sql;
    /** 默认真实组件，验证只读路径不会重新解析发布卖家资格。 */
    @SpyBean private CurrentSellerResolver sellerResolver;
    private Category root;
    private Category child;

    /** 测试事务只隔离夹具，不能当成生产查询具有快照事务或发布回滚的证明。 */
    @BeforeEach
    void setUp() {
        root = categories.save(CategoryDomainService.create("服装", null, 0));
        child = categories.save(CategoryDomainService.create("上衣", root, 0));
        clearInvocations(sellerResolver);
        sql.clear();
    }

    @AfterEach
    void tearDown() {
        try {
            verifyNoInteractions(sellerResolver);
        } finally {
            sql.stop();
        }
    }

    /** 完整分页只有count/本页主表/批量SKU三条SQL，且不带回页外规格。 */
    @Test
    void returnsFullPageUsingThreeActualSelects() {
        Product excluded = product("页外", root, ProductStatus.ON);
        Product older = product("较旧", root, ProductStatus.DRAFT);
        Product newer = product("较新", child, ProductStatus.OFF);
        sku(excluded, "不可混入", 1L, 1, 1);
        Sku disabled = sku(newer, "禁用规格", 0L, 0, 0);
        Sku olderSku = sku(older, "旧商品规格", Long.MAX_VALUE, Integer.MAX_VALUE, 1);
        Sku enabled = sku(newer, "启用规格", 9900L, 1, 1);
        sql.clear();
        ProductPageRequest request = new ProductPageRequest();
        request.setSize(2);

        PageResult<ProductResponse> result = query.page(request);

        assertEquals(3, result.getTotal());
        assertEquals(1, result.getPage());
        assertEquals(2, result.getSize());
        assertEquals(List.of(newer.getId(), older.getId()), ids(result));
        assertEquals("较新", result.getList().getFirst().getName());
        assertEquals(child.getId(), result.getList().getFirst().getCategoryId());
        assertEquals("OFF", result.getList().getFirst().getStatus());
        assertTrue(result.getList().getFirst().getAttributes().isEmpty());
        assertEquals(List.of(disabled.getId(), enabled.getId()), result.getList().getFirst().getSkus().stream()
                .map(item -> item.getId()).toList());
        assertEquals(newer.getId(), result.getList().getFirst().getSkus().getFirst().getProductId());
        assertEquals(0, result.getList().getFirst().getSkus().getFirst().getStatus());
        assertEquals(0L, result.getList().getFirst().getSkus().getFirst().getPrice());
        assertEquals(0, result.getList().getFirst().getSkus().getFirst().getStock());
        assertEquals(olderSku.getId(), result.getList().get(1).getSkus().getFirst().getId());
        assertEquals(Long.MAX_VALUE, result.getList().get(1).getSkus().getFirst().getPrice());
        assertEquals(Integer.MAX_VALUE, result.getList().get(1).getSkus().getFirst().getStock());
        assertEquals(3, sql.selects().size());
        assertEquals(1, sql.selects().stream().filter(statement -> statement.contains("from sku")).count());
        assertTrue(sql.selects().stream().anyMatch(statement -> statement.contains("limit")));
        assertTrue(sql.selects().stream().noneMatch(statement -> statement.contains("join") || statement.contains("from category")));
    }

    /** 沿用详情语义：读取已存数据不重跑发布资格、类目启用或后来增加的必填项。 */
    @Test
    void filtersExactCategoryAndStatusWithoutPublicationRevalidation() {
        Product matching = product("纯棉上衣", root, ProductStatus.ON);
        product("纯棉草稿", root, ProductStatus.DRAFT);
        product("羊毛", root, ProductStatus.ON);
        product("纯棉子类", child, ProductStatus.ON);
        sku(matching, null, 0L, 0, 0);
        categories.update(root.getId(), category -> category.setStatus(CommonStatus.DISABLED));
        templates.save(AttributeTemplateDomainService.create(root, "发布后新增必填", null, false, true));
        sql.clear();
        ProductPageRequest request = new ProductPageRequest();
        request.setKeyword(" 纯棉 ");
        request.setStatus("ON");
        request.setCategoryId(root.getId());
        var result = query.page(request);
        assertEquals(List.of(matching.getId()), ids(result));
        assertEquals(1, result.getTotal());
        assertEquals(1, result.getList().getFirst().getSkus().size());
        assertEquals(" 纯棉 ", request.getKeyword());
        assertEquals(3, sql.selects().size());
    }

    /** 无匹配类目只有商品count，空页不额外请求SKU或类目。 */
    @Test
    void returnsEmptyForMissingCategoryWithoutSkuSelect() {
        product("其他类目有商品", root, ProductStatus.ON);
        sql.clear();
        ProductPageRequest request = new ProductPageRequest();
        request.setCategoryId(Long.MAX_VALUE);
        var result = query.page(request);
        assertTrue(result.getList().isEmpty());
        assertEquals(0, result.getTotal());
        assertEquals(1, result.getPage());
        assertEquals(10, result.getSize());
        assertEquals(1, sql.selects().size());
        assertTrue(sql.selects().getFirst().contains("from product"));
    }

    /** 超出末页保留准确total，不因跳过SKU查询而误设total=0。 */
    @Test
    void preservesTotalBeyondLastPageAndReturnsEmptySkuForSkuLessProduct() {
        Product noSkus = product("无规格存储夹具", root, ProductStatus.DRAFT);
        ProductPageRequest request = new ProductPageRequest();
        var first = query.page(request);
        assertEquals(List.of(noSkus.getId()), ids(first));
        assertTrue(first.getList().getFirst().getSkus().isEmpty());
        request.setPage(Integer.MAX_VALUE);
        sql.clear();
        var beyond = query.page(request);
        assertEquals(1, beyond.getTotal());
        assertEquals(Integer.MAX_VALUE, beyond.getPage());
        assertTrue(beyond.getList().isEmpty());
        assertTrue(sql.selects().stream().noneMatch(statement -> statement.contains("from sku")));
    }

    /** 只隔离匹配页：页外坏数据不会被全量查询后在内存筛选而意外读到。 */
    @Test
    void doesNotLoadCorruptSkuOutsideSelectedPage() {
        Product outside = product("旧商品", root, ProductStatus.ON);
        Sku broken = sku(outside, "页外坏规格", 1L, 1, 1);
        jdbc.update("UPDATE sku SET status=2 WHERE id=?", broken.getId());
        Product selected = product("新商品", root, ProductStatus.DRAFT);
        sku(selected, null, 1L, 1, 1);
        ProductPageRequest request = new ProductPageRequest();
        request.setSize(1);
        assertEquals(List.of(selected.getId()), ids(query.page(request)));
    }

    /** 页内主表或SKU损坏均整页500，不过滤节点、不返回部分商品。 */
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void failsWholePageForCorruptSelectedData(boolean main) {
        Product product = product("商品", root, ProductStatus.ON);
        Sku saved = sku(product, null, 1L, 1, 1);
        if (main) {
            jdbc.update("UPDATE product SET attributes='[]' WHERE id=?", product.getId());
        } else {
            jdbc.update("UPDATE sku SET status=2 WHERE id=?", saved.getId());
        }
        BizException error = assertThrows(BizException.class, () -> query.page(new ProductPageRequest()));
        assertEquals(ErrorCode.INTERNAL_ERROR.getCode(), error.getCode());
    }

    /** Query边界真正阻断数据库访问，不仅依赖HTTP校验注解。 */
    @ParameterizedTest
    @ValueSource(strings = {"size", "status", "category"})
    void rejectsInvalidInputWithoutSql(String mode) {
        ProductPageRequest request = new ProductPageRequest();
        switch (mode) {
            case "size" -> request.setSize(101);
            case "status" -> request.setStatus("INVALID");
            case "category" -> request.setCategoryId(0L);
            default -> throw new AssertionError(mode);
        }
        sql.clear();
        BizException error = assertThrows(BizException.class, () -> query.page(request));
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), error.getCode());
        assertTrue(sql.selects().isEmpty());
    }

    /** 夹具直接存不同状态仅为查询验证，不代表已实现上下架用例。 */
    private Product product(String name, Category category, ProductStatus status) {
        Product product = ProductDomainService.create(name, category, SELLER, null,
                List.of(ProductDomainService.createSku(null, 1L, 1, 1)), List.of());
        product.setStatus(status);
        return products.save(product);
    }

    private Sku sku(Product product, String spec, Long price, Integer stock, Integer status) {
        Sku sku = ProductDomainService.createSku(spec, price, stock, status);
        sku.setProductId(product.getId());
        return skus.save(sku);
    }

    private List<Long> ids(PageResult<ProductResponse> page) {
        return page.getList().stream().map(ProductResponse::getId).toList();
    }
}
