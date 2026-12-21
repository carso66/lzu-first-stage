package com.xingyun.training.product.application.facade.query.impl;

import com.xingyun.training.product.application.facade.domain.ProductDomainFacade;
import com.xingyun.training.product.application.facade.domain.impl.ProductDomainFacadeImpl;
import com.xingyun.training.product.client.request.ProductPageRequest;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.api.PageResult;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.repository.ProductRepository;
import com.xingyun.training.product.domain.aggregate.product.repository.SkuRepository;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import com.xingyun.training.product.domain.service.ProductDomainService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** 真实Query、领域门面和MapStruct的分页编排测试：Mock仅控制仓储结果/故障。 */
@ExtendWith(MockitoExtension.class)
class ProductPageQueryTest {
    @Mock private ProductRepository products;
    @Mock private SkuRepository skus;
    /** 仅在参数解析测试中隔离领域门面，观察Query传出的领域类型与规范化数据。 */
    @Mock private ProductDomainFacade domainMock;
    private ProductDomainFacadeImpl domain;
    private ProductQueryFacadeImpl query;

    @BeforeEach
    void setUp() {
        domain = new ProductDomainFacadeImpl(products, skus);
        query = new ProductQueryFacadeImpl(domain);
    }

    /** 只查一次主表页和一次批量规格；仓储页序与每个商品规格顺序均保留。 */
    @Test
    void groupsAllSkusByPageIdsAndConvertsCompleteResponse() {
        Product newer = product(20L, ProductStatus.OFF);
        Product older = product(10L, ProductStatus.DRAFT);
        List<Product> main = new ArrayList<>(List.of(newer, older));
        Sku first = sku(100L, 10L, 1);
        Sku disabled = sku(101L, 10L, 0);
        Sku last = sku(200L, 20L, 1);
        List<Sku> batch = new ArrayList<>(List.of(first, disabled, last));
        when(products.page(1, 10, null, null, null)).thenReturn(PageResult.of(main, 33, 1, 10));
        when(skus.findByProductIds(List.of(20L, 10L))).thenReturn(batch);

        var result = query.page(new ProductPageRequest());

        assertEquals(33, result.getTotal());
        assertEquals(1, result.getPage());
        assertEquals(10, result.getSize());
        assertEquals(List.of(20L, 10L), result.getList().stream().map(item -> item.getId()).toList());
        assertEquals("OFF", result.getList().get(0).getStatus());
        assertEquals("DRAFT", result.getList().get(1).getStatus());
        var details = result.getList().get(1);
        assertEquals("商品10", details.getName());
        assertEquals(30L, details.getCategoryId());
        assertEquals(Map.of("面料", "棉"), details.getAttributes());
        assertEquals(List.of(100L, 101L), details.getSkus().stream().map(item -> item.getId()).toList());
        var converted = details.getSkus().get(1);
        assertEquals(10L, converted.getProductId());
        assertEquals("规格101", converted.getSpec());
        assertEquals(0L, converted.getPrice());
        assertEquals(0, converted.getStock());
        assertEquals(0, converted.getStatus());
        // 来源集合、嵌套对象、属性映射被修改后，客户端响应仍是独立快照。
        disabled.setSpec("改写来源");
        older.getAttributes().clear();
        batch.clear();
        main.clear();
        assertEquals(2, result.getList().size());
        assertEquals(2, details.getSkus().size());
        assertEquals("规格101", converted.getSpec());
        assertEquals("棉", details.getAttributes().get("面料"));
        verify(products).page(1, 10, null, null, null);
        verify(skus).findByProductIds(List.of(20L, 10L));
        verifyNoMoreInteractions(products, skus);
    }

    /** 没有匹配与页码超出末页都保持真实元数据，空页完全不查规格。 */
    @ParameterizedTest
    @MethodSource("emptyPages")
    void preservesEmptyPageMetadataWithoutSkuLookup(int page, long total) {
        ProductPageRequest request = new ProductPageRequest();
        request.setPage(page);
        when(products.page(page, 10, null, null, null)).thenReturn(PageResult.of(List.of(), total, page, 10));
        var result = query.page(request);
        assertNotNull(result.getList());
        assertTrue(result.getList().isEmpty());
        assertEquals(total, result.getTotal());
        assertEquals(page, result.getPage());
        assertEquals(10, result.getSize());
        verifyNoInteractions(skus);
    }

    private static Stream<Arguments> emptyPages() {
        return Stream.of(Arguments.of(1, 0L), Arguments.of(9, 2L));
    }

    /** 没有匹配规格的商品仍有自己的空列表，不把别的商品规格串过去。 */
    @Test
    void assignsIndependentEmptyListsWhenProductsHaveNoSkus() {
        Product first = product(20L, ProductStatus.ON);
        Product second = product(10L, ProductStatus.ON);
        when(products.page(1, 10, null, null, null)).thenReturn(PageResult.of(List.of(first, second), 2, 1, 10));
        when(skus.findByProductIds(List.of(20L, 10L))).thenReturn(List.of());
        var result = query.page(new ProductPageRequest());
        assertTrue(result.getList().get(0).getSkus().isEmpty());
        assertTrue(result.getList().get(1).getSkus().isEmpty());
        assertNotSame(first.getSkus(), second.getSkus());
    }

    /** 状态严格转为领域枚举，关键词trim/空白处理，且不改调用者请求。 */
    @ParameterizedTest
    @MethodSource("normalizedFilters")
    void normalizesOnlyKeywordAndPassesExactCategory(String keyword, String expectedKeyword, String rawStatus,
                                                       ProductStatus expectedStatus) {
        ProductPageRequest request = new ProductPageRequest();
        request.setPage(2);
        request.setSize(100);
        request.setKeyword(keyword);
        request.setStatus(rawStatus);
        request.setCategoryId(999L);
        when(domainMock.page(2, 100, expectedKeyword, expectedStatus, 999L))
                .thenReturn(PageResult.of(List.of(), 0, 2, 100));
        var result = new ProductQueryFacadeImpl(domainMock).page(request);
        assertTrue(result.getList().isEmpty());
        assertEquals(keyword, request.getKeyword());
        assertEquals(rawStatus, request.getStatus());
        assertEquals(100, request.getSize());
        verify(domainMock).page(2, 100, expectedKeyword, expectedStatus, 999L);
        verifyNoMoreInteractions(domainMock);
        verifyNoInteractions(products, skus);
    }

    private static Stream<Arguments> normalizedFilters() {
        return Stream.of(Arguments.of(" 棉 ", "棉", "DRAFT", ProductStatus.DRAFT),
                Arguments.of("  ", null, "ON", ProductStatus.ON),
                Arguments.of(null, null, "OFF", ProductStatus.OFF), Arguments.of("棉", "棉", null, null));
    }

    /** Query即使绕过HTTP @Valid调用也守住边界，坏输入不读取仓储。 */
    @ParameterizedTest
    @MethodSource("invalidRequests")
    void rejectsInvalidRequestBeforeDomainAccess(ProductPageRequest request) {
        BizException error = assertThrows(BizException.class,
                () -> new ProductQueryFacadeImpl(domainMock).page(request));
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), error.getCode());
        verifyNoInteractions(domainMock, products, skus);
    }

    private static Stream<Arguments> invalidRequests() {
        List<ProductPageRequest> cases = new ArrayList<>();
        cases.add(null);
        for (Integer value : Arrays.asList(null, 0, -1)) {
            ProductPageRequest request = new ProductPageRequest();
            request.setPage(value);
            cases.add(request);
        }
        for (Integer value : Arrays.asList(null, 0, -1, 101, Integer.MAX_VALUE)) {
            ProductPageRequest request = new ProductPageRequest();
            request.setSize(value);
            cases.add(request);
        }
        for (Long value : List.of(0L, -1L)) {
            ProductPageRequest request = new ProductPageRequest();
            request.setCategoryId(value);
            cases.add(request);
        }
        for (String value : List.of("", " ", "on", " ON ", "UNKNOWN")) {
            ProductPageRequest request = new ProductPageRequest();
            request.setStatus(value);
            cases.add(request);
        }
        return cases.stream().map(request -> Arguments.of(request));
    }

    /** 领域门面的独立入口也不依赖仓储替它纠正坏页码。 */
    @Test
    void domainRejectsInvalidPageArgumentsWithoutRepositoryAccess() {
        assertCode(ErrorCode.PARAM_ERROR, () -> domain.page(0, 10, null, null, null));
        assertCode(ErrorCode.PARAM_ERROR, () -> domain.page(1, 0, null, null, null));
        assertCode(ErrorCode.PARAM_ERROR, () -> domain.page(1, 101, null, null, null));
        assertCode(ErrorCode.PARAM_ERROR, () -> domain.page(1, 10, null, null, 0L));
        verifyNoInteractions(products, skus);
    }

    /** 仓储返回坏页/坏商品，必须先拒绝，不能拿坏ID去批量查规格。 */
    @ParameterizedTest
    @MethodSource("brokenPages")
    void rejectsBrokenMainPageBeforeSkuLookup(PageResult<Product> broken) {
        when(products.page(1, 10, null, null, null)).thenReturn(broken);
        assertCode(ErrorCode.INTERNAL_ERROR, () -> query.page(new ProductPageRequest()));
        verifyNoInteractions(skus);
    }

    private static Stream<Arguments> brokenPages() {
        Product noId = product(10L, ProductStatus.ON);
        noId.setId(null);
        return Stream.of(Arguments.of((Object) null), Arguments.of(PageResult.of(null, 0, 1, 10)),
                Arguments.of(PageResult.of(List.of(), -1, 1, 10)),
                Arguments.of(PageResult.of(List.of(), 0, 2, 10)),
                Arguments.of(PageResult.of(List.of(), 0, 1, 9)),
                Arguments.of(PageResult.of(Arrays.asList((Product) null), 1, 1, 10)),
                Arguments.of(PageResult.of(List.of(noId), 1, 1, 10)),
                Arguments.of(PageResult.of(List.of(product(0L, ProductStatus.ON)), 1, 1, 10)),
                Arguments.of(PageResult.of(List.of(product(10L, ProductStatus.ON), product(10L, ProductStatus.ON)), 2, 1, 10)),
                Arguments.of(PageResult.of(List.of(product(10L, ProductStatus.ON)), 0, 1, 10)),
                Arguments.of(PageResult.of(java.util.Collections.nCopies(11, product(10L, ProductStatus.ON)), 11, 1, 10)));
    }

    /** 批量结果错误时整页失败，不能过滤错归属/null/重复规格返回部分数据。 */
    @ParameterizedTest
    @MethodSource("brokenBatches")
    void rejectsBrokenBatchBeforeAssigningAnySkuList(List<Sku> batch) {
        Product product = product(10L, ProductStatus.ON);
        List<Sku> original = product.getSkus();
        doReturn(PageResult.of(List.of(product), 1, 1, 10)).when(products).page(1, 10, null, null, null);
        when(skus.findByProductIds(List.of(10L))).thenReturn(batch);
        assertCode(ErrorCode.INTERNAL_ERROR, () -> query.page(new ProductPageRequest()));
        assertSame(original, product.getSkus());
    }

    private static Stream<Arguments> brokenBatches() {
        Sku nullParent = sku(100L, 10L, 1);
        nullParent.setProductId(null);
        Sku nullId = sku(100L, 10L, 1);
        nullId.setId(null);
        return Stream.of(Arguments.of((Object) null), Arguments.of(Arrays.asList((Sku) null)),
                Arguments.of(List.of(sku(100L, 999L, 1))), Arguments.of(List.of(nullParent)),
                Arguments.of(List.of(nullId)), Arguments.of(List.of(sku(0L, 10L, 1))),
                Arguments.of(List.of(sku(100L, 10L, 1), sku(100L, 10L, 0))));
    }

    /** 主表故障、批量故障和响应转换故障全部失败，不吞异常返回空列表。 */
    @Test
    void propagatesReadAndConversionFailures() {
        BizException mainFailure = new BizException(ErrorCode.INTERNAL_ERROR);
        when(products.page(1, 10, null, null, null)).thenThrow(mainFailure);
        assertSame(mainFailure, assertThrows(BizException.class, () -> query.page(new ProductPageRequest())));
        verifyNoInteractions(skus);
        Product product = product(10L, ProductStatus.ON);
        // 此前抛异常的桩必须用doReturn重设，不能再次执行旧桩。
        doReturn(PageResult.of(List.of(product), 1, 1, 10)).when(products).page(1, 10, null, null, null);
        BizException batchFailure = new BizException(ErrorCode.INTERNAL_ERROR);
        when(skus.findByProductIds(List.of(10L))).thenThrow(batchFailure);
        assertSame(batchFailure, assertThrows(BizException.class, () -> query.page(new ProductPageRequest())));
        Sku broken = sku(100L, 10L, 1);
        broken.setPrice(null);
        // 此前已配置抛异常，重设桩时用doReturn，避免when(...)本身触发旧异常。
        doReturn(List.of(broken)).when(skus).findByProductIds(List.of(10L));
        assertCode(ErrorCode.INTERNAL_ERROR, () -> query.page(new ProductPageRequest()));
    }

    /** 领域夹具的状态只为读取测试，不代表执行过上下架用例。 */
    private static Product product(Long id, ProductStatus status) {
        Product product = new Product();
        product.setId(id);
        product.setName("商品" + id);
        product.setCategoryId(30L);
        product.setSellerId(200L);
        product.setStatus(status);
        product.setAttributes(new LinkedHashMap<>(Map.of("面料", "棉")));
        product.setSkus(new ArrayList<>());
        return product;
    }

    private static Sku sku(Long id, Long productId, int status) {
        Sku sku = ProductDomainService.createSku("规格" + id, 0L, 0, status);
        sku.setId(id);
        sku.setProductId(productId);
        return sku;
    }

    private void assertCode(ErrorCode code, org.junit.jupiter.api.function.Executable action) {
        assertEquals(code.getCode(), assertThrows(BizException.class, action).getCode());
    }
}
