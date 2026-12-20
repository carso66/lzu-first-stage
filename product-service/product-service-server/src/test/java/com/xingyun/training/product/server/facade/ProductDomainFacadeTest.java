package com.xingyun.training.product.server.facade;

import com.xingyun.training.product.application.facade.domain.ProductDomainFacade;
import com.xingyun.training.product.application.facade.domain.impl.ProductDomainFacadeImpl;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.api.PageResult;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.model.product.Product;
import com.xingyun.training.product.domain.model.product.Sku;
import com.xingyun.training.product.domain.model.product.valueobject.Price;
import com.xingyun.training.product.domain.model.product.valueobject.Stock;
import com.xingyun.training.product.domain.repository.ProductRepository;
import com.xingyun.training.product.domain.repository.SkuRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest
@Transactional
class ProductDomainFacadeTest {

    @Autowired
    private ProductDomainFacade products;

    @Autowired
    private TransactionTemplate transaction;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private SkuRepository skuRepository;

    private Sku sku(String spec, int stock) {
        Sku sku = new Sku();
        sku.setSpec(spec);
        sku.setPrice(Price.of(9900L));
        sku.setStock(Stock.of(stock));
        return sku;
    }

    private Product shirt(String name) {
        Product product = new Product();
        product.setName(name);
        product.setCategoryId(3L);
        product.setAttributes(Map.of("颜色", "红色、蓝色", "尺码", "M、L"));
        product.setSkus(List.of(sku("红色-M", 1), sku("蓝色-L", 10)));
        return product;
    }

    @Test
    void shouldCreateDraftAndLoadBothSkus() {
        Product shirt = shirt("纯棉短袖 T恤");
        shirt.setStatus(ProductStatus.ON);
        shirt.getSkus().get(1).setStatus(0);
        Product saved = products.create(shirt);

        assertNotNull(saved.getId());
        Product detail = products.getById(saved.getId());
        assertEquals(ProductStatus.DRAFT, detail.getStatus());
        assertEquals(shirt.getAttributes(), detail.getAttributes());
        assertEquals(2, detail.getSkus().size());
        for (Sku sku : detail.getSkus()) {
            assertNotNull(sku.getId());
            assertEquals(saved.getId(), sku.getProductId());
            assertEquals(9900L, sku.getPrice().getValue());
        }
        assertEquals(1, detail.getSkus().get(0).getStatus());
        assertEquals(0, detail.getSkus().get(1).getStatus());
        assertEquals(1, detail.getSkus().get(0).getStock().getValue());
        assertEquals(10, detail.getSkus().get(1).getStock().getValue());
    }

    @Test
    void shouldReportProductNotFound() {
        BizException error = assertThrows(BizException.class, () -> products.getById(Long.MAX_VALUE));
        assertEquals(ErrorCode.PRODUCT_NOT_FOUND.getCode(), error.getCode());
    }

    @Test
    void shouldKeepSkuDetailsAndFilterByCurrentStatus() {
        Product first = products.create(shirt("纯棉短袖"));
        Product second = products.create(shirt("纯棉长袖"));
        products.updateStatus(first.getId(), ProductStatus.ON);
        products.updateStatus(second.getId(), ProductStatus.ON);

        PageResult<Product> page = products.page(1, 10, "纯棉", ProductStatus.ON, 3L);
        assertEquals(2, page.getTotal());
        assertEquals(List.of(second.getId(), first.getId()),
                page.getList().stream().map(Product::getId).toList());
        for (Product product : page.getList()) {
            assertEquals(2, product.getSkus().size());
            for (Sku sku : product.getSkus()) {
                assertEquals(product.getId(), sku.getProductId());
            }
        }
        products.updateStatus(first.getId(), ProductStatus.OFF);
        assertEquals(1, products.page(1, 10, "纯棉", ProductStatus.ON, 3L).getTotal());
        assertEquals(ProductStatus.OFF, products.getById(first.getId()).getStatus());
        assertEquals(2, products.getById(first.getId()).getSkus().size());
    }

    @Test
    void shouldBatchLoadOnceAndSkipEmptyPage() {
        ProductRepository productRepo = mock(ProductRepository.class);
        SkuRepository skuRepo = mock(SkuRepository.class);
        ProductDomainFacade facade = new ProductDomainFacadeImpl(productRepo, skuRepo);
        Product first = new Product();
        first.setId(11L);
        Product second = new Product();
        second.setId(12L);
        when(productRepo.page(1, 2, null, null, null))
                .thenReturn(PageResult.of(List.of(first, second), 2L, 1, 2));
        when(productRepo.page(2, 2, null, null, null))
                .thenReturn(PageResult.of(List.of(), 2L, 2, 2));

        assertEquals(2, facade.page(2, 2, null, null, null).getTotal());
        verifyNoInteractions(skuRepo);
        facade.page(1, 2, null, null, null);
        verify(skuRepo).listByProductIds(List.of(11L, 12L));
        verifyNoMoreInteractions(skuRepo);
        assertEquals(List.of(), first.getSkus());
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void shouldRollBackProductAndFirstSkuWhenSecondInsertFails() {
        Product shirt = shirt("回滚测试");
        // spec 列最长 128 个字符，让第二条 INSERT 在 H2 中失败。
        shirt.getSkus().get(1).setSpec("x".repeat(129));
        assertThrows(DataIntegrityViolationException.class,
                () -> transaction.executeWithoutResult(status -> products.create(shirt)));

        // 主键已回填，说明前两次插入执行过；事务结束后重新查库确认回滚。
        assertNotNull(shirt.getId());
        assertNotNull(shirt.getSkus().get(0).getId());
        assertTrue(productRepository.findById(shirt.getId()).isEmpty());
        assertTrue(skuRepository.listByProductIds(List.of(shirt.getId())).isEmpty());
    }
}
