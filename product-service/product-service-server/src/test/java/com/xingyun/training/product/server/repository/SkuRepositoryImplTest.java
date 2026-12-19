package com.xingyun.training.product.server.repository;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.domain.model.product.Sku;
import com.xingyun.training.product.domain.model.product.valueobject.Price;
import com.xingyun.training.product.domain.model.product.valueobject.Stock;
import com.xingyun.training.product.domain.repository.SkuRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/** SKU 仓储集成测试，验证规格查询、扣减条件与并发防超卖。 */
@SpringBootTest
@Transactional
class SkuRepositoryImplTest {

    @Autowired
    private SkuRepository repository;

    @Autowired
    private JdbcTemplate jdbc;

    private Sku newSku(Long productId, String spec, int stock) {
        Sku sku = new Sku();
        sku.setProductId(productId);
        sku.setSpec(spec);
        sku.setPrice(Price.of(9900L));
        sku.setStock(Stock.of(stock));
        sku.setStatus(CommonStatus.ENABLED.getCode());
        return sku;
    }

    private int stockOf(Long id) {
        return repository.findById(id).orElseThrow().getStock().getValue();
    }

    @Test
    void shouldSaveAndReadBackPriceAndStock() {
        Sku sku = newSku(8L, "红色-M", 0);

        Sku saved = repository.save(sku);

        assertNotNull(sku.getId());
        assertEquals(sku.getId(), saved.getId());
        assertNotNull(saved.getCreatedAt());
        assertEquals(saved.getCreatedAt(), saved.getUpdatedAt());
        assertEquals(0, saved.getVersion());
        Sku actual = repository.findById(saved.getId()).orElseThrow();
        assertEquals(sku, actual);
        assertEquals(9900L, actual.getPrice().getValue());
        assertEquals(0, actual.getStock().getValue());
    }

    @Test
    void shouldRejectNullAndExistingIdOnInsert() {
        Sku sku = newSku(8L, "红色-M", 1);
        sku.setId(10L);

        BizException missing = assertThrows(BizException.class, () -> repository.save(null));
        BizException withId = assertThrows(BizException.class, () -> repository.save(sku));

        assertEquals(ErrorCode.PARAM_ERROR.getCode(), missing.getCode());
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), withId.getCode());
    }

    @Test
    void shouldListOnlyRequestedProductsInSkuIdOrder() {
        Sku first = repository.save(newSku(8L, "红色-M", 1));
        repository.save(newSku(9L, "蓝色-S", 2));
        Sku second = repository.save(newSku(10L, "黑色-L", 3));
        Sku third = repository.save(newSku(8L, "红色-L", 4));

        List<Sku> result = repository.listByProductIds(List.of(10L, 8L));

        assertEquals(List.of(first, second, third), result);
    }

    @Test
    void shouldReturnEmptyWhenNoProductIdsProvided() {
        repository.save(newSku(8L, "红色-M", 1));

        assertTrue(repository.listByProductIds(List.of()).isEmpty());
        assertTrue(repository.listByProductIds(null).isEmpty());
    }

    @Test
    void shouldDeductRequestedQuantityDownToZeroOnlyForTargetSku() {
        Sku target = repository.save(newSku(8L, "红色-M", 5));
        Sku other = repository.save(newSku(8L, "红色-L", 5));

        assertTrue(repository.deductStock(target.getId(), 2));
        assertEquals(3, stockOf(target.getId()));
        assertTrue(repository.deductStock(target.getId(), 3));
        assertEquals(0, stockOf(target.getId()));
        assertFalse(repository.deductStock(target.getId(), 1));
        assertEquals(0, stockOf(target.getId()));
        assertEquals(5, stockOf(other.getId()));
    }

    @Test
    void shouldKeepStockWhenQuantityExceedsRemainder() {
        Sku saved = repository.save(newSku(8L, "红色-M", 2));

        assertFalse(repository.deductStock(saved.getId(), 3));
        assertEquals(2, stockOf(saved.getId()));
    }

    @Test
    void shouldRefuseDisabledSkuEvenWithEnoughStock() {
        Sku sku = newSku(8L, "红色-M", 5);
        sku.setStatus(CommonStatus.DISABLED.getCode());
        repository.save(sku);

        assertFalse(repository.deductStock(sku.getId(), 1));
        assertEquals(5, stockOf(sku.getId()));
    }

    @Test
    void shouldReturnFalseWhenSkuIsMissing() {
        assertTrue(repository.findById(-1L).isEmpty());
        assertFalse(repository.deductStock(-1L, 1));
    }

    @Test
    void shouldRejectZeroAndNegativeQuantities() {
        Sku saved = repository.save(newSku(8L, "红色-M", 5));

        for (int quantity : List.of(0, -1)) {
            BizException error = assertThrows(BizException.class,
                    () -> repository.deductStock(saved.getId(), quantity));
            assertEquals(ErrorCode.PARAM_ERROR.getCode(), error.getCode());
        }
        assertEquals(5, stockOf(saved.getId()));
    }

    /** 工作线程需要看见已提交的初始库存，因此本方法关闭测试事务并手动清理。 */
    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void shouldSellLastUnitToExactlyOneOfTenBuyers() throws Exception {
        int buyers = 10;
        CountDownLatch ready = new CountDownLatch(buyers);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Boolean>> results = new ArrayList<>();
        Long skuId = repository.save(newSku(8L, "限量款", 1)).getId();

        try (ExecutorService pool = Executors.newFixedThreadPool(buyers)) {
            for (int i = 0; i < buyers; i++) {
                results.add(pool.submit(() -> {
                    ready.countDown();
                    if (!start.await(10, TimeUnit.SECONDS)) {
                        throw new IllegalStateException("等待并发扣减开始超时");
                    }
                    return repository.deductStock(skuId, 1);
                }));
            }

            assertTrue(ready.await(10, TimeUnit.SECONDS), "10 个线程未全部就绪");
            start.countDown();

            int successes = 0;
            int rejections = 0;
            for (Future<Boolean> result : results) {
                // 工作线程抛异常时 get 会让测试失败，避免误算成正常拒绝。
                if (result.get(15, TimeUnit.SECONDS)) {
                    successes++;
                } else {
                    rejections++;
                }
            }

            assertEquals(1, successes);
            assertEquals(9, rejections);
            assertEquals(0, stockOf(skuId));
        } finally {
            jdbc.update("DELETE FROM sku WHERE id = ?", skuId);
        }
    }
}
