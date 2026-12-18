package com.xingyun.training.product.server;

import com.xingyun.training.product.client.facade.ProductFacade;
import com.xingyun.training.product.client.request.StockDeductRequest;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.model.product.Price;
import com.xingyun.training.product.domain.model.product.Product;
import com.xingyun.training.product.domain.model.product.Sku;
import com.xingyun.training.product.domain.model.product.Stock;
import com.xingyun.training.product.domain.repository.ProductRepository;
import com.xingyun.training.product.domain.repository.SkuRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class StockDeductionConcurrencyTest {
    @Autowired private ProductFacade productFacade;
    @Autowired private ProductRepository productRepository;
    @Autowired private SkuRepository skuRepository;

    @Test
    void tenConcurrentCallsCannotOversellOneUnit() throws InterruptedException {
        // Arrange
        Product product = new Product();
        product.setName("last item");
        product.setCategoryId(1L);
        product.setStatus(ProductStatus.ON);
        product.setAttributes(java.util.Map.of());
        product = productRepository.save(product);

        Sku sku = new Sku();
        sku.setProductId(product.getId());
        sku.setPrice(new Price(100));
        sku.setStock(new Stock(1));
        sku.setStatus(1);
        sku = skuRepository.save(sku);
        Long skuId = sku.getId();

        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(10);
        AtomicInteger success = new AtomicInteger();
        AtomicInteger rejected = new AtomicInteger();
        AtomicInteger unexpected = new AtomicInteger();
        ExecutorService pool = Executors.newFixedThreadPool(10);
        for (int i = 0; i < 10; i++) {
            pool.submit(() -> {
                try {
                    start.await();
                    StockDeductRequest request = new StockDeductRequest();
                    request.setQuantity(1);
                    productFacade.deductStock(skuId, request);
                    success.incrementAndGet();
                } catch (BizException e) {
                    if (e.getCode() == ErrorCode.STOCK_NOT_ENOUGH.getCode()) {
                        rejected.incrementAndGet();
                    } else {
                        unexpected.incrementAndGet();
                    }
                } catch (Exception e) {
                    unexpected.incrementAndGet();
                } finally {
                    done.countDown();
                }
            });
        }

        // Act
        start.countDown();
        boolean completed = done.await(10, TimeUnit.SECONDS);
        pool.shutdownNow();

        // Assert
        assertTrue(completed);
        assertEquals(1, success.get());
        assertEquals(9, rejected.get());
        assertEquals(0, unexpected.get());
        assertEquals(0, skuRepository.findById(skuId).orElseThrow().getStock().quantity());
    }
}
