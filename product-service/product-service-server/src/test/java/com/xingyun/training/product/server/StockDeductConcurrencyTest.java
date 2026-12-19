package com.xingyun.training.product.server;

import com.xingyun.training.product.client.facade.ProductFacade;
import com.xingyun.training.product.client.request.StockDeductRequest;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.repository.SkuRepository;
import com.xingyun.training.product.infrastructure.db.entity.ProductPO;
import com.xingyun.training.product.infrastructure.db.entity.SkuPO;
import com.xingyun.training.product.infrastructure.db.mapper.ProductMapper;
import com.xingyun.training.product.infrastructure.db.mapper.SkuMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * <p> @description 10 线程抢 1 件库存的防超卖测试（真实 H2，条件更新）。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@SpringBootTest
class StockDeductConcurrencyTest {

    private static final int THREADS = 10;

    @Autowired
    private ProductFacade productFacade;

    @Autowired
    private SkuMapper skuMapper;

    @Autowired
    private ProductMapper productMapper;

    @Autowired
    private SkuRepository skuRepository;

    @Test
    void tenThreadsDeductingOneStockOnlyOneSucceeds() throws Exception {
        // Arrange: 预置 ON 状态商品及 stock = 1 的启用 SKU
        ProductPO product = new ProductPO();
        product.setName("并发测试商品");
        product.setCategoryId(1L);
        product.setStatus(ProductStatus.ON.name());
        productMapper.insert(product);

        SkuPO sku = new SkuPO();
        sku.setProductId(product.getId());
        sku.setSpec("并发测试规格");
        sku.setPrice(9900L);
        sku.setStock(1);
        sku.setStatus(1);
        skuMapper.insert(sku);
        Long skuId = sku.getId();

        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch doneLatch = new CountDownLatch(THREADS);
        AtomicInteger success = new AtomicInteger();
        AtomicInteger rejected = new AtomicInteger();

        for (int i = 0; i < THREADS; i++) {
            pool.submit(() -> {
                try {
                    startLatch.await();
                    StockDeductRequest request = new StockDeductRequest();
                    request.setQuantity(1);
                    productFacade.deductStock(skuId, request);
                    success.incrementAndGet();
                } catch (BizException e) {
                    if (e.getCode() == ProductServiceErrorCode.STOCK_NOT_ENOUGH.getCode()) {
                        rejected.incrementAndGet();
                    }
                } catch (Exception ignored) {
                    // 其它异常不计入成功/库存不足
                } finally {
                    doneLatch.countDown();
                }
            });
        }

        // Act: 鸣枪同时开跑，等待全部结束
        startLatch.countDown();
        doneLatch.await();
        pool.shutdown();
        pool.awaitTermination(5, TimeUnit.SECONDS);

        // Assert: 恰好 1 成功、9 拒绝，库内库存精确为 0
        assertEquals(1, success.get());
        assertEquals(9, rejected.get());
        assertEquals(0, skuRepository.findById(skuId).orElseThrow().getStock().getQuantity());
    }
}
