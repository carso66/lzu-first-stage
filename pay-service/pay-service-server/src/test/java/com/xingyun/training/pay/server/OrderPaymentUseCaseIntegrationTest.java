package com.xingyun.training.pay.server;

import com.xingyun.training.pay.application.ability.ProductAbilityProvider;
import com.xingyun.training.pay.application.ability.UserAbilityProvider;
import com.xingyun.training.pay.application.facade.cmd.OrderCmdFacade;
import com.xingyun.training.pay.application.facade.cmd.PaymentCmdFacade;
import com.xingyun.training.pay.application.facade.domain.OrderDomainFacade;
import com.xingyun.training.pay.application.facade.domain.impl.OrderDomainFacadeImpl;
import com.xingyun.training.pay.client.request.CreateOrderRequest;
import com.xingyun.training.pay.client.request.CreatePaymentRequest;
import com.xingyun.training.pay.client.request.OrderItemRequest;
import com.xingyun.training.pay.client.response.OrderResponse;
import com.xingyun.training.pay.client.response.PaymentResponse;
import com.xingyun.training.pay.common.api.ErrorCode;
import com.xingyun.training.pay.common.api.PageResult;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.model.OrderStatus;
import com.xingyun.training.pay.common.model.PaymentStatus;
import com.xingyun.training.pay.domain.ability.product.ProductAbility;
import com.xingyun.training.pay.domain.ability.user.UserAbility;
import com.xingyun.training.pay.domain.model.order.Order;
import com.xingyun.training.pay.domain.model.order.OrderItem;
import com.xingyun.training.pay.domain.model.payment.Payment;
import com.xingyun.training.pay.domain.repository.OrderRepository;
import com.xingyun.training.pay.domain.repository.PaymentRepository;
import com.xingyun.training.pay.domain.valueobject.BuyerInfo;
import com.xingyun.training.pay.domain.valueobject.ProductInfo;
import com.xingyun.training.pay.domain.valueobject.SkuInfo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 第 10 步：通过真实 Spring 上下文、事务代理和 H2 验证订单/支付用例的提交、回滚与并发行为。
 *
 * <p>跨域能力（用户、商品）用 Mockito 替身，只模拟远程依赖的返回；本地用例 Bean、
 * 领域服务、事务代理、门面和 MyBatis-Plus 仓储全部使用生产实现。测试本身不加
 * {@code @Transactional}，否则会掩盖生产事务是否真的开启、提交或回滚。</p>
 *
 * <p>订单门面额外包一层仅测试可见的可控委托，用于模拟“条件更新影响 0 行”；
 * 其余调用都原样转给生产门面，不改变生产代码。</p>
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:w3_usecase_integration_test;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE;LOCK_TIMEOUT=10000",
        "spring.datasource.hikari.maximum-pool-size=16",
        "spring.cloud.nacos.discovery.enabled=false",
        "spring.cloud.nacos.config.enabled=false",
        "mybatis-plus.configuration.local-cache-scope=STATEMENT"
})
@Import({OrderRepositoryIntegrationTest.SqlCaptureConfiguration.class,
        OrderPaymentUseCaseIntegrationTest.ControllableOrderDomainFacadeConfiguration.class})
class OrderPaymentUseCaseIntegrationTest {

    /** 与 OrderRepositoryIntegrationTest 相同的故障注入标记，确认确实命中了第二条明细插入。 */
    private static final String INJECTED_ITEM_INSERT_FAILURE = "W3_TEST_INJECTED_ITEM_INSERT_FAILURE";

    @Autowired private OrderCmdFacade orderCmdFacade;
    @Autowired private PaymentCmdFacade paymentCmdFacade;
    @Autowired private OrderRepository orderRepository;
    @Autowired private PaymentRepository paymentRepository;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private PlatformTransactionManager transactionManager;
    @Autowired private OrderRepositoryIntegrationTest.SqlRecorder sql;
    @Autowired private ControllableOrderDomainFacade controllableOrderDomainFacade;

    @MockBean private UserAbilityProvider userAbilityProvider;
    @MockBean private ProductAbilityProvider productAbilityProvider;

    private UserAbility userAbility;
    private ProductAbility productAbility;

    @BeforeEach
    void setUp() {
        // 每个测试从空表和干净的可控标记开始，避免测试之间互相污染。
        jdbc.update("DELETE FROM order_item");
        jdbc.update("DELETE FROM orders");
        jdbc.update("DELETE FROM payment");
        controllableOrderDomainFacade.allowMarkPaid();
        sql.stop();
        sql.clear();
        userAbility = org.mockito.Mockito.mock(UserAbility.class);
        productAbility = org.mockito.Mockito.mock(ProductAbility.class);
        when(userAbilityProvider.getDefault()).thenReturn(userAbility);
        when(productAbilityProvider.getDefault()).thenReturn(productAbility);
    }

    @AfterEach
    void tearDown() {
        // SQL 记录器使用 ThreadLocal，测试失败也必须清理，避免影响后续用例。
        sql.stop();
    }

    @Test
    void createOrderCommitsSnapshotsAndDeductsStockInsideRealTransaction() {
        stubBuyer(7L, 1);
        when(productAbility.getSku(10L)).thenReturn(sku(10L, 100L, 500L));
        when(productAbility.getSku(11L)).thenReturn(sku(11L, 101L, 300L));
        when(productAbility.getProduct(100L)).thenReturn(product(100L, "纯棉T恤"));
        when(productAbility.getProduct(101L)).thenReturn(product(101L, "袜子"));
        List<Boolean> deductSawActiveTransaction = new ArrayList<>();
        when(productAbility.deductStock(10L, 2)).thenAnswer(invocation -> {
            deductSawActiveTransaction.add(TransactionSynchronizationManager.isActualTransactionActive());
            return true;
        });
        when(productAbility.deductStock(11L, 3)).thenAnswer(invocation -> {
            deductSawActiveTransaction.add(TransactionSynchronizationManager.isActualTransactionActive());
            return true;
        });

        long before = System.currentTimeMillis();
        OrderResponse response = orderCmdFacade.create(
                orderRequest(itemRequest(10L, 2), itemRequest(11L, 3)));
        long after = System.currentTimeMillis();

        assertNotNull(response.getOrderNo());
        assertTrue(response.getOrderNo().matches("ORD[0-9a-f]{32}"), "订单号应为 ORD + 32 位小写十六进制 UUID");
        assertEquals(7L, response.getBuyerId());
        assertEquals("CREATED", response.getStatus());
        assertEquals(1900L, response.getAmount());
        assertTrue(response.getCreatedAt() >= before && response.getCreatedAt() <= after);

        // 事务代理已经提交：在测试线程的新查询中应能看到订单主表和两条明细快照。
        Map<String, Object> orderRow = jdbc.queryForMap(
                "SELECT buyer_id, status, amount, version FROM orders WHERE order_no=?", response.getOrderNo());
        assertEquals(7L, ((Number) orderRow.get("buyer_id")).longValue());
        assertEquals("CREATED", orderRow.get("status"));
        assertEquals(1900L, ((Number) orderRow.get("amount")).longValue());
        assertEquals(0, ((Number) orderRow.get("version")).intValue());

        List<Map<String, Object>> itemRows = jdbc.queryForList(
                "SELECT sku_id, product_name, price, quantity, amount FROM order_item "
                        + "WHERE order_no=? ORDER BY id", response.getOrderNo());
        assertEquals(2, itemRows.size());
        assertEquals(10L, ((Number) itemRows.get(0).get("sku_id")).longValue());
        assertEquals("纯棉T恤", itemRows.get(0).get("product_name"));
        assertEquals(500L, ((Number) itemRows.get(0).get("price")).longValue());
        assertEquals(2, ((Number) itemRows.get(0).get("quantity")).intValue());
        assertEquals(1000L, ((Number) itemRows.get(0).get("amount")).longValue());
        assertEquals(11L, ((Number) itemRows.get(1).get("sku_id")).longValue());
        assertEquals("袜子", itemRows.get(1).get("product_name"));
        assertEquals(300L, ((Number) itemRows.get(1).get("price")).longValue());
        assertEquals(3, ((Number) itemRows.get(1).get("quantity")).intValue());
        assertEquals(900L, ((Number) itemRows.get(1).get("amount")).longValue());

        // 两个远程扣减都应发生在 @Transactional 真正开启的事务内；方法返回时事务已提交结束。
        assertEquals(List.of(true, true), deductSawActiveTransaction);
        assertFalse(TransactionSynchronizationManager.isActualTransactionActive(), "用例返回后不应残留事务");
        verify(productAbility).deductStock(10L, 2);
        verify(productAbility).deductStock(11L, 3);
    }

    @Test
    void createOrderDoesNotPersistAndRethrowsWhenSecondStockDeductionFails() {
        stubBuyer(7L, 1);
        when(productAbility.getSku(10L)).thenReturn(sku(10L, 100L, 500L));
        when(productAbility.getSku(11L)).thenReturn(sku(11L, 101L, 300L));
        when(productAbility.getProduct(100L)).thenReturn(product(100L, "纯棉T恤"));
        when(productAbility.getProduct(101L)).thenReturn(product(101L, "袜子"));
        when(productAbility.deductStock(10L, 2)).thenReturn(true);
        when(productAbility.deductStock(11L, 3))
                .thenThrow(new BizException(ErrorCode.STOCK_NOT_ENOUGH));

        BizException exception = assertThrows(BizException.class, () -> orderCmdFacade.create(
                orderRequest(itemRequest(10L, 2), itemRequest(11L, 3))));

        assertEquals(ErrorCode.STOCK_NOT_ENOUGH.getCode(), exception.getCode());
        // 扣库存阶段尚未写入本地订单，因此本项证明“不落库且原异常上抛”；真实事务回滚由下一条明细插入失败的测试证明。
        // 商品域无回补接口，不在这里伪造补扣调用。
        verify(productAbility).deductStock(10L, 2);
        verify(productAbility).deductStock(11L, 3);
        assertEquals(0, countRows("orders"));
        assertEquals(0, countRows("order_item"));
        assertFalse(TransactionSynchronizationManager.isActualTransactionActive());
    }

    @Test
    void createOrderRollsBackInsertedOrderAndItemsWhenSecondItemInsertFails() {
        stubBuyer(7L, 1);
        when(productAbility.getSku(10L)).thenReturn(sku(10L, 100L, 500L));
        when(productAbility.getSku(11L)).thenReturn(sku(11L, 101L, 300L));
        when(productAbility.getProduct(100L)).thenReturn(product(100L, "纯棉T恤"));
        when(productAbility.getProduct(101L)).thenReturn(product(101L, "袜子"));
        when(productAbility.deductStock(anyLong(), anyInt())).thenReturn(true);
        sql.clear();
        sql.failOnItemInsert(2);

        RuntimeException exception;
        try {
            exception = assertThrows(RuntimeException.class, () -> orderCmdFacade.create(
                    orderRequest(itemRequest(10L, 2), itemRequest(11L, 3))));
        } finally {
            sql.stop();
        }

        // 故障发生时主表与第一条明细已执行 INSERT、两个库存均已扣减，事务必须把已插入的两表全部撤销。
        assertTrue(hasCauseMessage(exception, INJECTED_ITEM_INSERT_FAILURE), "应命中第二条明细插入故障");
        verify(productAbility, times(2)).deductStock(anyLong(), anyInt());
        assertEquals(0, countRows("orders"));
        assertEquals(0, countRows("order_item"));
        assertFalse(TransactionSynchronizationManager.isActualTransactionActive());
    }

    @Test
    void mockSuccessCommitsBothConditionalUpdatesAndReturnsSuccess() {
        seedOrderAndPayment("ORD-PAY-OK", "PAY-OK", OrderStatus.CREATED, PaymentStatus.INIT);
        stubBuyer(7L, 1);

        PaymentResponse response = paymentCmdFacade.mockSuccess("PAY-OK");

        assertEquals("PAY-OK", response.getPaymentNo());
        assertEquals("ORD-PAY-OK", response.getOrderNo());
        assertEquals(1900L, response.getAmount());
        assertEquals("SUCCESS", response.getStatus());
        assertPaymentState("PAY-OK", PaymentStatus.SUCCESS, 1);
        assertOrderState("ORD-PAY-OK", OrderStatus.PAID, 1);
        assertFalse(TransactionSynchronizationManager.isActualTransactionActive(), "mockSuccess 返回后事务应已提交");
    }

    @Test
    void mockSuccessRollsBackPaymentWhenOrderConditionalUpdateMisses() {
        seedOrderAndPayment("ORD-PAY-RB", "PAY-RB", OrderStatus.CREATED, PaymentStatus.INIT);
        stubBuyer(7L, 1);
        // 模拟“读到订单 CREATED 后、条件更新前被并发修改”的竞态：支付条件更新已执行，订单更新返回 false。
        controllableOrderDomainFacade.rejectMarkPaid();

        BizException exception = assertThrows(BizException.class,
                () -> paymentCmdFacade.mockSuccess("PAY-RB"));

        assertEquals(ErrorCode.INVALID_STATUS.getCode(), exception.getCode());
        // 支付单先被更新为 SUCCESS，但订单条件更新失败使整个事务回滚；两表都应保持原状态与版本 0。
        assertPaymentState("PAY-RB", PaymentStatus.INIT, 0);
        assertOrderState("ORD-PAY-RB", OrderStatus.CREATED, 0);
        assertFalse(TransactionSynchronizationManager.isActualTransactionActive());

        // 撤掉注入后重试应成功，证明回滚没有留下半更新或只读事务。
        controllableOrderDomainFacade.allowMarkPaid();
        PaymentResponse retried = paymentCmdFacade.mockSuccess("PAY-RB");
        assertEquals("SUCCESS", retried.getStatus());
        assertPaymentState("PAY-RB", PaymentStatus.SUCCESS, 1);
        assertOrderState("ORD-PAY-RB", OrderStatus.PAID, 1);
    }

    @Test
    void concurrentMockSuccessReturnsSameSuccessAndUpdatesBothTablesOnce() throws Exception {
        seedOrderAndPayment("ORD-PAY-CONC", "PAY-CONC", OrderStatus.CREATED, PaymentStatus.INIT);
        stubBuyer(7L, 1);

        List<PaymentResponse> responses = concurrently(10,
                () -> paymentCmdFacade.mockSuccess("PAY-CONC"));

        assertEquals(10, responses.size());
        assertTrue(responses.stream().allMatch(response -> "SUCCESS".equals(response.getStatus())
                        && "PAY-CONC".equals(response.getPaymentNo())),
                "所有并发成功请求都应返回同一支付单的 SUCCESS 结果");
        // 行锁把并发请求串行化：首次真正更新两表，后到的请求读取 SUCCESS 幂等返回，不再递增版本。
        assertPaymentState("PAY-CONC", PaymentStatus.SUCCESS, 1);
        assertOrderState("ORD-PAY-CONC", OrderStatus.PAID, 1);
    }

    @Test
    void createPaymentCommitsNewPaymentThenReusesInitOnRepeat() {
        seedOrder("ORD-CREATE-ONE", OrderStatus.CREATED);
        stubBuyer(7L, 1);

        CreatePaymentRequest firstRequest = paymentRequest("ORD-CREATE-ONE");
        firstRequest.setChannel("任意渠道");
        PaymentResponse first = paymentCmdFacade.create(firstRequest);

        assertNotNull(first.getPaymentNo());
        assertTrue(first.getPaymentNo().matches("PAY[0-9a-f]{32}"), "支付单号应为 PAY + 32 位小写十六进制 UUID");
        assertEquals("ORD-CREATE-ONE", first.getOrderNo());
        assertEquals(1900L, first.getAmount());
        assertEquals("INIT", first.getStatus());
        assertEquals(1, countRows("payment"));

        PaymentResponse second = paymentCmdFacade.create(paymentRequest("ORD-CREATE-ONE"));

        assertEquals(first.getPaymentNo(), second.getPaymentNo());
        assertEquals("INIT", second.getStatus());
        assertEquals(1, countRows("payment"), "重复发起同一订单不应再插入支付单");
        assertPaymentState(first.getPaymentNo(), PaymentStatus.INIT, 0);
    }

    @Test
    void concurrentCreatePaymentReturnsOnePaymentNoAndPersistsSingleRow() throws Exception {
        seedOrder("ORD-CREATE-CONC", OrderStatus.CREATED);
        stubBuyer(7L, 1);

        List<PaymentResponse> responses = concurrently(10,
                () -> paymentCmdFacade.create(paymentRequest("ORD-CREATE-CONC")));

        assertEquals(10, responses.size());
        Set<String> paymentNos = responses.stream().map(PaymentResponse::getPaymentNo).collect(Collectors.toSet());
        assertEquals(1, paymentNos.size(), "并发发起支付应最终拿到同一个支付单号");
        assertTrue(responses.stream().allMatch(response -> "INIT".equals(response.getStatus())
                        && "ORD-CREATE-CONC".equals(response.getOrderNo())
                        && 1900L == response.getAmount()),
                "所有并发成功请求都应返回同一订单的 INIT 支付单");
        String paymentNo = paymentNos.iterator().next();
        assertTrue(paymentNo.matches("PAY[0-9a-f]{32}"));
        assertEquals(1, countRows("payment"), "唯一索引保证同一订单最终只有一条支付单");
        assertPaymentState(paymentNo, PaymentStatus.INIT, 0);
    }

    @Test
    void createPaymentRejectsExistingFailedPaymentAsDuplicatePay() {
        seedOrderAndPayment("ORD-DUP", "PAY-DUP", OrderStatus.CREATED, PaymentStatus.FAILED);
        stubBuyer(7L, 1);

        BizException exception = assertThrows(BizException.class,
                () -> paymentCmdFacade.create(paymentRequest("ORD-DUP")));

        assertEquals(ErrorCode.DUPLICATE_PAY.getCode(), exception.getCode());
        assertEquals(1, countRows("payment"));
        assertPaymentState("PAY-DUP", PaymentStatus.FAILED, 0);
    }

    @Test
    void createPaymentRejectsPaidOrderWithInvalidStatusBeforeCreatingPayment() {
        seedOrderAndPayment("ORD-PAID", "PAY-PAID", OrderStatus.PAID, PaymentStatus.SUCCESS);
        stubBuyer(7L, 1);

        BizException exception = assertThrows(BizException.class,
                () -> paymentCmdFacade.create(paymentRequest("ORD-PAID")));

        assertEquals(ErrorCode.INVALID_STATUS.getCode(), exception.getCode());
        assertEquals(1, countRows("payment"));
        assertPaymentState("PAY-PAID", PaymentStatus.SUCCESS, 0);
    }

    private void stubBuyer(long buyerId, int status) {
        BuyerInfo buyer = new BuyerInfo();
        buyer.setBuyerId(buyerId);
        buyer.setAccountId(100L + buyerId);
        buyer.setName("测试买家");
        buyer.setStatus(status);
        when(userAbility.currentBuyer()).thenReturn(buyer);
    }

    private SkuInfo sku(long skuId, long productId, long price) {
        SkuInfo sku = new SkuInfo();
        sku.setSkuId(skuId);
        sku.setProductId(productId);
        sku.setSpec("默认规格");
        sku.setPrice(price);
        sku.setStock(99);
        sku.setStatus(1);
        sku.setProductStatus("ON");
        sku.setSellable(Boolean.TRUE);
        return sku;
    }

    private ProductInfo product(long productId, String name) {
        ProductInfo product = new ProductInfo();
        product.setProductId(productId);
        product.setName(name);
        return product;
    }

    private OrderItemRequest itemRequest(long skuId, int quantity) {
        OrderItemRequest request = new OrderItemRequest();
        request.setSkuId(skuId);
        request.setQuantity(quantity);
        return request;
    }

    private CreateOrderRequest orderRequest(OrderItemRequest... items) {
        CreateOrderRequest request = new CreateOrderRequest();
        request.setItems(new ArrayList<>(List.of(items)));
        return request;
    }

    private CreatePaymentRequest paymentRequest(String orderNo) {
        CreatePaymentRequest request = new CreatePaymentRequest();
        request.setOrderNo(orderNo);
        return request;
    }

    /** 固定两条明细、合计 1900 分的订单测试夹具；金额与明细 sum 保持一致。 */
    private Order order(String orderNo, OrderStatus status) {
        OrderItem first = new OrderItem();
        first.setOrderNo(orderNo);
        first.setSkuId(10L);
        first.setProductName("纯棉T恤");
        first.setPrice(500L);
        first.setQuantity(2);
        first.setAmount(1000L);
        OrderItem second = new OrderItem();
        second.setOrderNo(orderNo);
        second.setSkuId(11L);
        second.setProductName("袜子");
        second.setPrice(300L);
        second.setQuantity(3);
        second.setAmount(900L);
        Order order = new Order();
        order.setOrderNo(orderNo);
        order.setBuyerId(7L);
        order.setStatus(status);
        order.setAmount(1900L);
        order.setItems(new ArrayList<>(List.of(first, second)));
        return order;
    }

    /** 固定 1900 分支付单夹具，幂等键与订单号一致，符合唯一键设计。 */
    private Payment payment(String paymentNo, String orderNo, PaymentStatus status) {
        Payment payment = new Payment();
        payment.setPaymentNo(paymentNo);
        payment.setOrderNo(orderNo);
        payment.setAmount(1900L);
        payment.setStatus(status);
        payment.setIdempotentKey(orderNo);
        return payment;
    }

    private void seedOrder(String orderNo, OrderStatus status) {
        transaction().executeWithoutResult(transactionStatus -> orderRepository.save(order(orderNo, status)));
    }

    private void seedOrderAndPayment(String orderNo, String paymentNo,
                                     OrderStatus orderStatus, PaymentStatus paymentStatus) {
        transaction().executeWithoutResult(transactionStatus -> {
            orderRepository.save(order(orderNo, orderStatus));
            paymentRepository.save(payment(paymentNo, orderNo, paymentStatus));
        });
    }

    private TransactionTemplate transaction() {
        return new TransactionTemplate(transactionManager);
    }

    private int countRows(String table) {
        // 表名只来自本测试中的固定字面量，不接收外部输入。
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class);
        return count == null ? 0 : count;
    }

    private void assertPaymentState(String paymentNo, PaymentStatus expectedStatus, int expectedVersion) {
        Map<String, Object> row = jdbc.queryForMap(
                "SELECT status, version FROM payment WHERE payment_no=?", paymentNo);
        assertEquals(expectedStatus.name(), row.get("status"));
        assertEquals(expectedVersion, ((Number) row.get("version")).intValue());
    }

    private void assertOrderState(String orderNo, OrderStatus expectedStatus, int expectedVersion) {
        Map<String, Object> row = jdbc.queryForMap(
                "SELECT status, version FROM orders WHERE order_no=?", orderNo);
        assertEquals(expectedStatus.name(), row.get("status"));
        assertEquals(expectedVersion, ((Number) row.get("version")).intValue());
    }

    /** 沿异常原因链寻找 SQL 插件标记，兼容 MyBatis/Spring 对异常的包装。 */
    private boolean hasCauseMessage(Throwable failure, String expected) {
        for (Throwable current = failure; current != null; current = current.getCause()) {
            if (expected.equals(current.getMessage())) {
                return true;
            }
        }
        return false;
    }

    /**
     * 用固定线程池和 ready/start 双 latch 让所有任务尽量同时开始。
     * 任一任务异常都会通过 Future.get 抛出 ExecutionException，让测试失败而不是静默丢线程。
     */
    private <T> List<T> concurrently(int threadCount, Callable<T> task) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(threadCount);
        CountDownLatch ready = new CountDownLatch(threadCount);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<T>> futures = new ArrayList<>(threadCount);
        try {
            for (int i = 0; i < threadCount; i++) {
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    if (!start.await(10, TimeUnit.SECONDS)) {
                        throw new IllegalStateException("并发测试等待统一开始超时");
                    }
                    return task.call();
                }));
            }
            assertTrue(ready.await(10, TimeUnit.SECONDS), "并发测试工作线程未就绪");
            start.countDown();
            List<T> results = new ArrayList<>(threadCount);
            for (Future<T> future : futures) {
                try {
                    results.add(future.get(30, TimeUnit.SECONDS));
                } catch (ExecutionException exception) {
                    // 把工作线程的真实异常作为测试失败原因抛回主线程，不包装成模糊的超时。
                    Throwable cause = exception.getCause();
                    if (cause instanceof Exception actual) {
                        throw actual;
                    }
                    throw new AssertionError("并发工作线程失败", cause);
                }
            }
            return results;
        } finally {
            start.countDown();
            pool.shutdownNow();
            pool.awaitTermination(5, TimeUnit.SECONDS);
        }
    }

    /** 仅测试上下文注册：以 @Primary 的可控包装门面替代注入到用例中的订单门面。 */
    @TestConfiguration(proxyBeanMethods = false)
    static class ControllableOrderDomainFacadeConfiguration {
        @Bean
        @Primary
        ControllableOrderDomainFacade controllableOrderDomainFacade(OrderDomainFacadeImpl delegate) {
            return new ControllableOrderDomainFacade(delegate);
        }
    }

    /** 委托真实订单门面；仅暴露一个开关，使条件更新在测试中返回 0 行。 */
    static class ControllableOrderDomainFacade implements OrderDomainFacade {
        private final OrderDomainFacade delegate;
        private volatile boolean rejectMarkPaid;

        ControllableOrderDomainFacade(OrderDomainFacade delegate) {
            this.delegate = delegate;
        }

        void rejectMarkPaid() {
            this.rejectMarkPaid = true;
        }

        void allowMarkPaid() {
            this.rejectMarkPaid = false;
        }

        @Override
        public Order save(Order order) {
            return delegate.save(order);
        }

        @Override
        public Order getByOrderNo(String orderNo) {
            return delegate.getByOrderNo(orderNo);
        }

        @Override
        public java.util.Optional<Order> findByOrderNo(String orderNo) {
            return delegate.findByOrderNo(orderNo);
        }

        @Override
        public PageResult<Order> page(Long buyerId, int page, int size, OrderStatus status) {
            return delegate.page(buyerId, page, size, status);
        }

        @Override
        public boolean markPaidIfCreated(String orderNo) {
            // 测试开关只模拟“条件更新未命中、影响行数为 0”，其余判断与生产实现完全一致。
            return !rejectMarkPaid && delegate.markPaidIfCreated(orderNo);
        }
    }
}
