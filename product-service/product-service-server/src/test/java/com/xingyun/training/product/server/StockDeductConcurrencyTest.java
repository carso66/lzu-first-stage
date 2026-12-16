package com.xingyun.training.product.server;

import com.xingyun.training.product.application.facade.cmd.ProductCmdFacade;
import com.xingyun.training.product.client.request.StockDeductRequest;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * <p> @description 并发扣库存集成测试：真实 H2 + 真实事务，10 个线程抢 1 件库存，只允许 1 个成功；
 * <p> 断言四件事：成功 1、失败 9、失败码全是 4202、库内 stock=0。**禁止 Mock 数据库**。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:mall_product;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE;LOCK_TIMEOUT=10000"
})
class StockDeductConcurrencyTest {

    /** 并发线程数 */
    private static final int THREADS = 10;
    /** 测试商品 id */
    private static final long PRODUCT_ID = 9000L;
    /** 测试 SKU id */
    private static final long SKU_ID = 9001L;
    /** 初始库存：只够 1 次扣减 */
    private static final int INITIAL_STOCK = 1;
    /** 超时秒数，防止用例卡死 */
    private static final long TIMEOUT_SECONDS = 30L;

    @Autowired
    private ProductCmdFacade productCmdFacade;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    /**
     * 每个用例前重建「库存=1」的数据，保证可重复执行。
     */
    @BeforeEach
    void resetStock() {
        jdbcTemplate.update("DELETE FROM sku WHERE id = ?", SKU_ID);
        jdbcTemplate.update("DELETE FROM product WHERE id = ?", PRODUCT_ID);
        jdbcTemplate.update("INSERT INTO product (id, name, category_id, status) VALUES (?, ?, ?, ?)",
                PRODUCT_ID, "并发测试商品", 1L, "ON");
        jdbcTemplate.update(
                "INSERT INTO sku (id, product_id, spec, price, stock, status) VALUES (?, ?, ?, ?, ?, ?)",
                SKU_ID, PRODUCT_ID, "颜色:白", 9900L, INITIAL_STOCK, 1);
    }

    /**
     * 10 线程同时扣 1 件：条件更新保证只有 1 个成功，其余全部 4202。
     */
    @Test
    void tenThreadsOnlyOneSucceeds() throws InterruptedException {
        CountDownLatch ready = new CountDownLatch(THREADS);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(THREADS);
        AtomicInteger success = new AtomicInteger();
        AtomicInteger failure = new AtomicInteger();
        List<Integer> errorCodes = Collections.synchronizedList(new ArrayList<>());
        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        try {
            for (int i = 0; i < THREADS; i++) {
                pool.submit(() -> {
                    ready.countDown();
                    try {
                        start.await();
                        productCmdFacade.deductStock(deductRequest());
                        success.incrementAndGet();
                    } catch (BizException e) {
                        failure.incrementAndGet();
                        errorCodes.add(e.getCode());
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    } finally {
                        done.countDown();
                    }
                });
            }
            // 两个 CountDownLatch：先等全部线程就绪，再统一放行，制造真实并发
            assertTrue(ready.await(TIMEOUT_SECONDS, TimeUnit.SECONDS), "线程未全部就绪");
            start.countDown();
            assertTrue(done.await(TIMEOUT_SECONDS, TimeUnit.SECONDS), "扣库存线程未在超时时间内结束");
        } finally {
            pool.shutdownNow();
        }

        // 断言 1：只有 1 次成功
        assertEquals(1, success.get());
        // 断言 2：其余 9 次全部失败
        assertEquals(THREADS - 1, failure.get());
        // 断言 3：失败原因必须是「库存不足 4202」，不能是 500
        assertEquals(THREADS - 1, errorCodes.size());
        assertTrue(errorCodes.stream()
                .allMatch(code -> code == ProductServiceErrorCode.STOCK_NOT_ENOUGH.getCode()));
        // 断言 4：库内库存必须被扣到 0，不允许超卖成 -1
        Integer stock = jdbcTemplate.queryForObject("SELECT stock FROM sku WHERE id = ?", Integer.class, SKU_ID);
        assertEquals(0, stock);
    }

    /**
     * 扣 1 件的请求。
     */
    private StockDeductRequest deductRequest() {
        StockDeductRequest request = new StockDeductRequest();
        request.setSkuId(SKU_ID);
        request.setQuantity(1);
        return request;
    }
}
