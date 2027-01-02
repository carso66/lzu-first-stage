package com.xingyun.training.product.server;

import com.xingyun.training.product.application.facade.cmd.SkuCmdFacade;
import com.xingyun.training.product.application.security.UserContext;
import com.xingyun.training.product.client.request.StockDeductRequest;
import com.xingyun.training.product.client.request.StockRestoreRequest;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.common.enums.product.ProductStatus;
import com.xingyun.training.product.common.model.LoginUser;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.entity.SkuDeductRecord;
import com.xingyun.training.product.domain.aggregate.product.repository.ProductRepository;
import com.xingyun.training.product.domain.aggregate.product.repository.SkuRepository;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import com.xingyun.training.product.infrastructure.port.rpc.user.UserProxy;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;

import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 集成测试：扣减记录 + 回补库存（重复/并发/无编号/异常路径）。
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
class SkuRestoreConcurrencyTest {

    @MockBean
    private UserProxy userProxy;

    @Autowired
    private SkuRepository skuRepository;

    @Autowired
    private SkuCmdFacade skuCmdFacade;

    @Autowired
    private ProductRepository productRepository;

    @AfterEach
    void clearContext() {
        UserContext.clear();
    }

    @Test
    void deductWithRequestIdShouldCreateRecord() {
        Sku sku = createSku(10);
        UserContext.set(new LoginUser(100L, 200L, "BUYER", "buyer"));
        StockDeductRequest request = new StockDeductRequest();
        request.setQuantity(2);
        request.setDeductRequestId("REQ-" + UUID.randomUUID());

        assertTrue(skuCmdFacade.deductStock(sku.getId(), request));

        assertEquals(8, stockOf(sku.getId()));
        SkuDeductRecord record = skuRepository.findByDeductRequestId(request.getDeductRequestId()).orElseThrow();
        assertEquals(sku.getId(), record.getSkuId());
        assertEquals(2, record.getQuantity());
        assertEquals(200L, record.getBuyerId());
        assertEquals(100L, record.getAccountId());
        assertEquals(SkuDeductRecord.STATUS_DEDUCTED, record.getStatus());
    }

    @Test
    void deductWithRequestIdShouldRejectSeller() {
        Sku sku = createSku(10);
        UserContext.set(new LoginUser(300L, 300L, "SELLER", "seller"));
        StockDeductRequest request = new StockDeductRequest();
        request.setQuantity(2);
        request.setDeductRequestId("REQ-" + UUID.randomUUID());

        BizException ex = assertThrows(BizException.class,
                () -> skuCmdFacade.deductStock(sku.getId(), request));

        assertEquals(ProductServiceErrorCode.FORBIDDEN.getCode(), ex.getCode());
        assertEquals(10, stockOf(sku.getId()));
        assertTrue(skuRepository.findByDeductRequestId(request.getDeductRequestId()).isEmpty());
    }

    @Test
    void repeatedRestoreShouldAddStockOnce() {
        Sku sku = createSku(10);
        String requestId = "REQ-" + UUID.randomUUID();
        createRecord(sku.getId(), requestId, 2, 200L);

        UserContext.set(new LoginUser(100L, 200L, "BUYER", "buyer"));
        assertTrue(skuCmdFacade.restoreStock(sku.getId(), restoreRequest(2, requestId)));
        assertTrue(skuCmdFacade.restoreStock(sku.getId(), restoreRequest(2, requestId)));

        assertEquals(12, stockOf(sku.getId()));
        assertEquals(SkuDeductRecord.STATUS_RESTORED,
                skuRepository.findByDeductRequestId(requestId).orElseThrow().getStatus());
    }

    @Test
    void concurrentRestoreShouldAddStockOnce() throws Exception {
        Sku sku = createSku(10);
        String requestId = "REQ-" + UUID.randomUUID();
        createRecord(sku.getId(), requestId, 1, 200L);

        int threads = 10;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threads);
        AtomicInteger success = new AtomicInteger();
        AtomicInteger wrong = new AtomicInteger();
        AtomicReference<Throwable> firstError = new AtomicReference<>();

        for (int i = 0; i < threads; i++) {
            pool.submit(() -> {
                ready.countDown();
                try {
                    start.await();
                    UserContext.set(new LoginUser(100L, 200L, "BUYER", "buyer"));
                    skuCmdFacade.restoreStock(sku.getId(), restoreRequest(1, requestId));
                    success.incrementAndGet();
                } catch (Throwable e) {
                    wrong.incrementAndGet();
                    firstError.compareAndSet(null, e);
                } finally {
                    UserContext.clear();
                    done.countDown();
                }
            });
        }

        ready.await();
        start.countDown();
        done.await(30, TimeUnit.SECONDS);
        pool.shutdown();

        assertEquals(10, success.get(), "first error: " + firstError.get());
        assertEquals(0, wrong.get());
        assertEquals(11, stockOf(sku.getId()));
    }

    @Test
    void restoreWithoutRequestIdShouldAddStockDirectly() {
        Sku sku = createSku(10);
        UserContext.set(new LoginUser(300L, 300L, "SELLER", "seller"));

        assertTrue(skuCmdFacade.restoreStock(sku.getId(), restoreRequest(3, null)));

        assertEquals(13, stockOf(sku.getId()));
    }

    @Test
    void restoreWithMissingRecordShouldThrowNotFound() {
        Sku sku = createSku(10);
        UserContext.set(new LoginUser(100L, 200L, "BUYER", "buyer"));
        String requestId = "MISSING-" + UUID.randomUUID();

        BizException ex = assertThrows(BizException.class,
                () -> skuCmdFacade.restoreStock(sku.getId(), restoreRequest(1, requestId)));

        assertEquals(ProductServiceErrorCode.DEDUCT_RECORD_NOT_FOUND.getCode(), ex.getCode());
        assertEquals(10, stockOf(sku.getId()));
    }

    @Test
    void restoreWithWrongOwnerShouldThrowForbidden() {
        Sku sku = createSku(10);
        String requestId = "REQ-" + UUID.randomUUID();
        createRecord(sku.getId(), requestId, 1, 999L);
        UserContext.set(new LoginUser(100L, 200L, "BUYER", "buyer"));

        BizException ex = assertThrows(BizException.class,
                () -> skuCmdFacade.restoreStock(sku.getId(), restoreRequest(1, requestId)));

        assertEquals(ProductServiceErrorCode.FORBIDDEN.getCode(), ex.getCode());
        assertEquals(10, stockOf(sku.getId()));
        assertEquals(SkuDeductRecord.STATUS_DEDUCTED,
                skuRepository.findByDeductRequestId(requestId).orElseThrow().getStatus());
    }

    @Test
    void restoreWithRequestIdShouldRejectSeller() {
        Sku sku = createSku(10);
        String requestId = "REQ-" + UUID.randomUUID();
        createRecord(sku.getId(), requestId, 1, 200L);
        UserContext.set(new LoginUser(300L, 300L, "SELLER", "seller"));

        BizException ex = assertThrows(BizException.class,
                () -> skuCmdFacade.restoreStock(sku.getId(), restoreRequest(1, requestId)));

        assertEquals(ProductServiceErrorCode.FORBIDDEN.getCode(), ex.getCode());
        assertEquals(10, stockOf(sku.getId()));
        assertEquals(SkuDeductRecord.STATUS_DEDUCTED,
                skuRepository.findByDeductRequestId(requestId).orElseThrow().getStatus());
    }

    private Sku createSku(int stock) {
        Product product = new Product();
        product.setName("restore-" + UUID.randomUUID());
        product.setCategoryId(9000L);
        product.setStatus(ProductStatus.ON);
        product = productRepository.save(product);

        Sku sku = new Sku();
        sku.setProductId(product.getId());
        sku.setSpec("restore-" + UUID.randomUUID());
        sku.setPrice(100L);
        sku.setStock(stock);
        sku.setStatus(1);
        return skuRepository.save(sku);
    }

    private void createRecord(Long skuId, String requestId, int quantity, Long buyerId) {
        SkuDeductRecord record = new SkuDeductRecord();
        record.setDeductRequestId(requestId);
        record.setSkuId(skuId);
        record.setQuantity(quantity);
        record.setBuyerId(buyerId);
        record.setAccountId(100L);
        record.setStatus(SkuDeductRecord.STATUS_DEDUCTED);
        skuRepository.saveDeductRecord(record);
    }

    private StockRestoreRequest restoreRequest(int quantity, String deductRequestId) {
        StockRestoreRequest request = new StockRestoreRequest();
        request.setQuantity(quantity);
        request.setDeductRequestId(deductRequestId);
        return request;
    }

    private int stockOf(Long skuId) {
        return skuRepository.findById(skuId).orElseThrow().getStock();
    }
}
