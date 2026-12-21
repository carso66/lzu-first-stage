package com.xingyun.training.product.server;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.api.PageResult;
import com.xingyun.training.product.common.domain.constants.PageConstants;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.ability.user.SellerIdentity;
import com.xingyun.training.product.domain.aggregate.category.repository.CategoryRepository;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.repository.ProductRepository;
import com.xingyun.training.product.domain.aggregate.product.repository.SkuRepository;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import com.xingyun.training.product.domain.service.CategoryDomainService;
import com.xingyun.training.product.domain.service.ProductDomainService;
import org.apache.ibatis.executor.statement.StatementHandler;
import org.apache.ibatis.plugin.Interceptor;
import org.apache.ibatis.plugin.Intercepts;
import org.apache.ibatis.plugin.Invocation;
import org.apache.ibatis.plugin.Signature;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 独立H2验证分页/精确类目/批量规格SQL；真实Mapper与转换器，不启动用户服务或HTTP监听。
 * 测试事务仅隔离准备数据，不作为发布/上下架的业务事务证明。
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:w2_product_page_persistence_test;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE",
        "spring.cloud.nacos.discovery.enabled=false",
        "spring.cloud.nacos.config.enabled=false"
})
@Import(ProductPagePersistenceIntegrationTest.SqlCaptureConfiguration.class)
@Transactional
class ProductPagePersistenceIntegrationTest {
    /** 仅准备存储夹具，不声称调用过远程有效卖家能力。 */
    private static final SellerIdentity SELLER = SellerIdentity.of(10L, 200L);
    @Autowired private ProductRepository products;
    @Autowired private SkuRepository skus;
    @Autowired private CategoryRepository categories;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private SqlRecorder recorder;
    private Category root;
    private Category child;
    private Category other;

    @BeforeEach
    void setUp() {
        root = categories.save(CategoryDomainService.create("服装", null, 0));
        child = categories.save(CategoryDomainService.create("上衣", root, 0));
        other = categories.save(CategoryDomainService.create("数码", null, 0));
        recorder.clear();
    }

    /** 删除当前线程的SQL记录，避免影响其他测试类或将SQL记录器带入生产。 */
    @AfterEach
    void clearRecorder() {
        recorder.stop();
    }

    /** 组合筛选必须同时成立，类目只精确匹配，不含子孙类目或其他类目。 */
    @Test
    void combinesKeywordStatusAndExactCategoryWithoutIncludingDescendants() {
        Product first = saveProduct("纯棉上衣一", root, ProductStatus.ON);
        Product second = saveProduct("纯棉上衣二", root, ProductStatus.ON);
        saveProduct("纯棉草稿", root, ProductStatus.DRAFT);
        saveProduct("羊毛上衣", root, ProductStatus.ON);
        saveProduct("纯棉子类商品", child, ProductStatus.ON);
        saveProduct("纯棉其他类目", other, ProductStatus.ON);
        recorder.clear();

        PageResult<Product> page = products.page(1, 10, " 纯棉 ", ProductStatus.ON, root.getId());

        assertEquals(List.of(second.getId(), first.getId()), ids(page));
        assertEquals(2, page.getTotal());
        assertEquals(1, page.getPage());
        assertEquals(10, page.getSize());
        assertEquals(2, recorder.selects().size());
        // SQL只有商品表，不为筛选类目而查类目表，也不做跨表JOIN。
        assertTrue(recorder.selects().stream().allMatch(sql -> sql.contains("from product")));
        assertTrue(recorder.selects().stream().noneMatch(sql -> sql.contains("join") || sql.contains("from category")));
    }

    /** 三种商品状态均保留；没传状态不应擅自只查上架商品。 */
    @Test
    void keepsAllProductStatesAndNormalizesBlankKeyword() {
        Product draft = saveProduct("草稿", root, ProductStatus.DRAFT);
        Product on = saveProduct("上架", root, ProductStatus.ON);
        Product off = saveProduct("下架", root, ProductStatus.OFF);
        assertEquals(List.of(off.getId(), on.getId(), draft.getId()),
                ids(products.page(1, 10, "   ", null, root.getId())));
        assertEquals(List.of(draft.getId()), ids(products.page(1, 10, null, ProductStatus.DRAFT, root.getId())));
        assertEquals(List.of(on.getId()), ids(products.page(1, 10, null, ProductStatus.ON, root.getId())));
        assertEquals(List.of(off.getId()), ids(products.page(1, 10, null, ProductStatus.OFF, root.getId())));
    }

    /** 不存在的正类目编号是无匹配筛选，不是404，也不能泄漏其他类目商品。 */
    @Test
    void returnsEmptyPageForMissingCategoryWithoutLookingItUp() {
        saveProduct("有数据的商品", root, ProductStatus.DRAFT);
        recorder.clear();
        PageResult<Product> page = products.page(1, 10, null, null, Long.MAX_VALUE);
        assertTrue(page.getList().isEmpty());
        assertEquals(0, page.getTotal());
        assertEquals(1, page.getPage());
        assertEquals(10, page.getSize());
        assertEquals(1, recorder.selects().size());
        assertTrue(recorder.selects().getFirst().contains("from product"));
    }

    /** 页码不会被溢出回第一页，末页外仍保留准确total和原始page/size。 */
    @Test
    void preservesTotalsForPartialAndFarBeyondLastPage() {
        Product first = saveProduct("商品一", root, ProductStatus.DRAFT);
        Product second = saveProduct("商品二", root, ProductStatus.DRAFT);
        Product third = saveProduct("商品三", root, ProductStatus.DRAFT);
        PageResult<Product> page1 = products.page(1, 2, null, null, root.getId());
        PageResult<Product> page2 = products.page(2, 2, null, null, root.getId());
        assertEquals(List.of(third.getId(), second.getId()), ids(page1));
        assertEquals(List.of(first.getId()), ids(page2));
        assertEquals(3, page1.getTotal());
        assertEquals(3, page2.getTotal());
        assertEquals(2, page2.getPage());
        assertEquals(2, page2.getSize());
        PageResult<Product> beyond = products.page(Integer.MAX_VALUE, 100, null, null, root.getId());
        assertTrue(beyond.getList().isEmpty());
        assertEquals(3, beyond.getTotal());
        assertEquals(Integer.MAX_VALUE, beyond.getPage());
        assertEquals(100, beyond.getSize());
    }

    /** 每页100合法但101必须拒绝，而非静默截断；实际分页SQL包含LIMIT。 */
    @Test
    void supportsHundredRowBoundaryUsingDatabasePagination() {
        List<Long> expected = new ArrayList<>();
        for (int i = 0; i < 101; i++) {
            expected.add(saveProduct("商品" + i, root, ProductStatus.DRAFT).getId());
        }
        Collections.reverse(expected);
        recorder.clear();
        PageResult<Product> first = products.page(PageConstants.DEFAULT_PAGE, PageConstants.MAX_SIZE,
                null, null, root.getId());
        assertEquals(expected.subList(0, 100), ids(first));
        assertEquals(101, first.getTotal());
        assertEquals(100, first.getSize());
        assertTrue(recorder.selects().stream().anyMatch(sql -> sql.contains("limit")));
        assertEquals(List.of(expected.getLast()), ids(products.page(2, 100, null, null, root.getId())));
        recorder.clear();
        BizException error = assertThrows(BizException.class, () -> products.page(1, 101, null, null, null));
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), error.getCode());
        assertTrue(recorder.selects().isEmpty());
    }

    /** 输入只是绑定值，不得成为SQL条件结构；本块沿用既有LIKE语义，不扩充搜索规则。 */
    @Test
    void bindsKeywordWithoutChangingWhereClause() {
        saveProduct("普通商品", root, ProductStatus.DRAFT);
        recorder.clear();
        assertEquals(0, products.page(1, 10, "' OR 1=1 --", null, root.getId()).getTotal());
        assertFalse(recorder.selects().getFirst().contains("' or 1=1 --"));
    }

    /** 批量规格按productId/id排序，不受传入编号顺序影响，保留禁用与零库存并排除其他商品。 */
    @Test
    void batchesAllSkuStatesInStableOrderWithDuplicateAndMissingIds() {
        Product first = saveProduct("商品一", root, ProductStatus.DRAFT);
        Product second = saveProduct("商品二", child, ProductStatus.OFF);
        Product excluded = saveProduct("不查询的商品", other, ProductStatus.ON);
        Sku secondSku = saveSku(second, "第二商品", 1L, 1, 1);
        Sku firstEnabled = saveSku(first, null, 0L, 0, 1);
        saveSku(excluded, "不得混入", 1L, 1, 1);
        Sku firstDisabled = saveSku(first, " 禁用 ", Long.MAX_VALUE, Integer.MAX_VALUE, 0);
        recorder.clear();

        List<Sku> result = skus.findByProductIds(List.of(second.getId(), first.getId(), second.getId(), Long.MAX_VALUE));

        assertEquals(List.of(firstEnabled, firstDisabled, secondSku), result);
        assertEquals(1, recorder.selects().size());
        String sql = recorder.selects().getFirst();
        assertTrue(sql.contains("from sku"));
        assertTrue(sql.contains("product_id in"));
        assertTrue(sql.contains("order by product_id asc,id asc"));
        assertFalse(sql.contains("join"));
    }

    /** 100个商品也只有一条规格SQL，不能把批量方法实现为循环100次单查。 */
    @Test
    void usesOneSelectForHundredProductIds() {
        Product first = saveProduct("商品", root, ProductStatus.DRAFT);
        Sku saved = saveSku(first, null, 0L, 0, 0);
        // 一个真实编号与99个无匹配编号构成完整100个筛选值，不需要伪造100个商品。
        List<Long> ids = new ArrayList<>();
        ids.add(first.getId());
        IntStream.range(0, 99).forEach(index -> ids.add(Long.MAX_VALUE - index));
        recorder.clear();
        assertEquals(List.of(saved), skus.findByProductIds(ids));
        assertEquals(1, recorder.selects().size());
    }

    /** 空集合零SQL；没有匹配时仍是非null空列表，不返回虚构规格。 */
    @Test
    void handlesEmptyAndUnmatchedIdsWithoutFullTableRead() {
        Product product = saveProduct("不应泄漏", root, ProductStatus.DRAFT);
        saveSku(product, null, 1L, 1, 1);
        recorder.clear();
        assertTrue(skus.findByProductIds(List.of()).isEmpty());
        assertTrue(recorder.selects().isEmpty());
        assertTrue(skus.findByProductIds(List.of(Long.MAX_VALUE)).isEmpty());
        assertEquals(1, recorder.selects().size());
    }

    /** 验证未来组装所需的两个仓储能力共三条SQL；本测试手动衔接，不冒充应用分页已完成。 */
    @Test
    void suppliesPageAndBatchUsingOnlyCountMainPageAndSkuSelect() {
        Product first = saveProduct("商品一", root, ProductStatus.DRAFT);
        Product second = saveProduct("商品二", root, ProductStatus.ON);
        Product third = saveProduct("第三条不在本页", root, ProductStatus.OFF);
        // 编号倒序，size=2只包含third/second，规格不应读到first。
        saveSku(first, "不在本页", 1L, 1, 1);
        Sku secondSku = saveSku(second, null, 0L, 0, 0);
        Sku thirdSku = saveSku(third, null, 1L, 1, 1);
        recorder.clear();

        PageResult<Product> page = products.page(1, 2, null, null, root.getId());
        List<Sku> batch = skus.findByProductIds(ids(page));

        assertEquals(List.of(third.getId(), second.getId()), ids(page));
        assertEquals(List.of(secondSku, thirdSku), batch);
        // 主表快照不偷偷附带/逐条查询SKU，完整聚合留给下一块的DomainFacade组装。
        assertTrue(page.getList().stream().allMatch(product -> product.getSkus().isEmpty()));
        assertEquals(3, recorder.selects().size());
        assertEquals(2, recorder.selects().stream().filter(sql -> sql.contains("from product")).count());
        assertEquals(1, recorder.selects().stream().filter(sql -> sql.contains("from sku")).count());
    }

    /** 任何坏存储值都令整个批量读取500，不静默过滤并伪造完整结果。 */
    @ParameterizedTest
    @ValueSource(strings = {"price=-1", "stock=-1", "status=2", "status=NULL"})
    void rejectsCorruptSkuInBatch(String fixedAssignment) {
        Product product = saveProduct("商品", root, ProductStatus.DRAFT);
        saveSku(product, "正常", 1L, 1, 1);
        Sku broken = saveSku(product, "坏数据", 1L, 1, 0);
        // 只有测试声明的固定白名单SQL片段，不从外部输入拼接。
        jdbc.update("UPDATE sku SET " + fixedAssignment + " WHERE id=?", broken.getId());
        BizException error = assertThrows(BizException.class, () -> skus.findByProductIds(List.of(product.getId())));
        assertEquals(ErrorCode.INTERNAL_ERROR.getCode(), error.getCode());
    }

    /** 仓储夹具直接设置状态只为筛选验证，不声称上下架用例已经实现。 */
    private Product saveProduct(String name, Category category, ProductStatus status) {
        Product product = ProductDomainService.create(name, category, SELLER, null,
                List.of(ProductDomainService.createSku(null, 1L, 1, 1)), List.of());
        product.setStatus(status);
        return products.save(product);
    }

    private Sku saveSku(Product product, String spec, Long price, Integer stock, Integer status) {
        Sku sku = ProductDomainService.createSku(spec, price, stock, status);
        sku.setProductId(product.getId());
        return skus.save(sku);
    }

    private List<Long> ids(PageResult<Product> page) {
        return page.getList().stream().map(Product::getId).toList();
    }

    /** 只在本测试上下文注册SQL记录插件，生产配置保持不变。 */
    @TestConfiguration(proxyBeanMethods = false)
    static class SqlCaptureConfiguration {
        @Bean
        SqlRecorder sqlRecorder() {
            return new SqlRecorder();
        }
    }

    /** 记录实际prepare的SQL，不用Mapper调用次数冒充数据库查询次数，不记录绑定值。 */
    @Intercepts(@Signature(type = StatementHandler.class, method = "prepare", args = {Connection.class, Integer.class}))
    static class SqlRecorder implements Interceptor {
        /**
         * MP静态countMsCache可能复用另一测试上下文的MappedStatement及记录器实例。
         * 捕获窗口按当前测试线程共享，才能将实际执行的count和主查询记入同一窗口。
         * 不清理/修改MP缓存，不改变生产SQL，仅在测试显式clear后开启记录。
         */
        private static final ThreadLocal<List<String>> STATEMENTS = new ThreadLocal<>();

        @Override
        public Object intercept(Invocation invocation) throws Throwable {
            StatementHandler handler = (StatementHandler) invocation.getTarget();
            List<String> active = STATEMENTS.get();
            if (active != null) {
                active.add(handler.getBoundSql().getSql().replaceAll("\\s+", " ").trim().toLowerCase(Locale.ROOT));
            }
            return invocation.proceed();
        }

        /** 只统计查询，夹具INSERT等写入不混入分页SQL证据。 */
        List<String> selects() {
            List<String> active = STATEMENTS.get();
            return active == null ? List.of()
                    : active.stream().filter(sql -> sql.startsWith("select ")).toList();
        }

        /** 开启或重置当前测试线程的捕获窗口，所有记录器实例汇入此窗口。 */
        void clear() {
            STATEMENTS.set(new ArrayList<>());
        }

        /** 测试结束明确移除窗口，其他测试的SQL不累积在当前线程。 */
        void stop() {
            STATEMENTS.remove();
        }
    }
}
