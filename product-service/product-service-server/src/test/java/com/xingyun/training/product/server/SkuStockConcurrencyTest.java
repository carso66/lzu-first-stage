package com.xingyun.training.product.server;

import com.xingyun.training.product.application.facade.domain.SkuDomainFacade;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.common.enums.product.ProductStatus;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.repository.ProductRepository;
import com.xingyun.training.product.domain.aggregate.product.repository.SkuRepository;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import com.xingyun.training.product.infrastructure.port.rpc.user.UserProxy;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 并发测试：10 线程抢最后 1 件库存，验证条件更新防超卖。
 *
 * <p>三断言：恰好 1 人抢到（success==1）、其余 9 人精确捕获 STOCK_NOT_ENOUGH/4202、
 * 库存归零（stock==0，绝不扣成负数）。
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
class SkuStockConcurrencyTest {

    @MockBean
    private UserProxy userProxy;

    @Autowired
    private SkuRepository skuRepository;

    @Autowired
    private SkuDomainFacade skuDomainFacade;

    @Autowired
    private ProductRepository productRepository;

    @Test
    void tenThreadsRaceForLastStock() throws Exception {
        // Arrange：库存仅 1 件
        Product product = new Product();
        product.setName("并发测试商品");
        product.setCategoryId(1L);
        product.setStatus(ProductStatus.ON);
        product = productRepository.save(product);

        Sku sku = new Sku();
        sku.setProductId(product.getId());
        sku.setSpec("256G 黑");
        sku.setPrice(699900L);
        sku.setStock(1);
        sku.setStatus(1);
        skuRepository.save(sku);
        Long skuId = sku.getId();

        int threads = 10;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threads);
        AtomicInteger success = new AtomicInteger();
        AtomicInteger rejected = new AtomicInteger();
        AtomicInteger wrongCode = new AtomicInteger();

        for (int i = 0; i < threads; i++) {
            pool.submit(() -> {
                ready.countDown();
                try {
                    start.await();
                    skuDomainFacade.deductStock(skuId, 1);
                    success.incrementAndGet();
                } catch (BizException e) {
                    if (e.getCode() == ProductServiceErrorCode.STOCK_NOT_ENOUGH.getCode()) {
                        rejected.incrementAndGet();
                    } else {
                        wrongCode.incrementAndGet();
                    }
                } catch (Exception e) {
                    wrongCode.incrementAndGet();
                } finally {
                    done.countDown();
                }
            });
        }

        ready.await();
        start.countDown();
        done.await(30, TimeUnit.SECONDS);
        pool.shutdown();

        // Assert：恰好 1 人成功、9 人 4202、库存归零
        assertEquals(1, success.get());
        assertEquals(9, rejected.get());
        assertEquals(0, wrongCode.get());
        assertEquals(0, skuRepository.findById(skuId).orElseThrow().getStock());
    }
}
