package com.xingyun.training.pay.server;

import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.xingyun.training.pay.common.api.ErrorCode;
import com.xingyun.training.pay.common.api.PageResult;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.model.OrderStatus;
import com.xingyun.training.pay.domain.model.order.Order;
import com.xingyun.training.pay.domain.model.order.OrderItem;
import com.xingyun.training.pay.domain.repository.OrderRepository;
import org.apache.ibatis.executor.statement.StatementHandler;
import org.apache.ibatis.plugin.Interceptor;
import org.apache.ibatis.plugin.Intercepts;
import org.apache.ibatis.plugin.Invocation;
import org.apache.ibatis.plugin.Signature;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 在独立 H2 中运行真实 MyBatis-Plus 仓储、Mapper 与转换器，验证订单聚合保存、批量组装、
 * 精确筛选分页和条件更新。本测试不启动外层测试事务：提交/回滚用 TransactionTemplate
 * 开启真实外层事务验证，不冒充第 10 步用例层事务验收。
 * 测试会用 JdbcTemplate 直接改库来构造损坏数据，因此把一级缓存限制在单条语句内，
 * 否则同一事务 SqlSession 会复用旧的查询结果，既看不到直接改动，也让 SQL 计数失真。
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:w3_order_repository_test;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE",
        "spring.cloud.nacos.discovery.enabled=false",
        "spring.cloud.nacos.config.enabled=false",
        "mybatis-plus.configuration.local-cache-scope=STATEMENT"
})
@Import(OrderRepositoryIntegrationTest.SqlCaptureConfiguration.class)
class OrderRepositoryIntegrationTest {
    /** 测试插件抛出的唯一标记，用来确认失败发生在第二条明细插入时，而不是误命中其他异常。 */
    private static final String INJECTED_ITEM_INSERT_FAILURE = "W3_TEST_INJECTED_ITEM_INSERT_FAILURE";

    @Autowired private OrderRepository orders;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private SqlRecorder sql;
    @Autowired private PlatformTransactionManager transactionManager;

    /** 每个测试都从空表开始，SQL 记录窗口也从测试准备数据之后开始。 */
    @BeforeEach
    void cleanTables() {
        jdbc.update("DELETE FROM order_item");
        jdbc.update("DELETE FROM orders");
        sql.clear();
        /*
         * MyBatis-Plus 3.5.7 把分页 count 的 MappedStatement 存放在静态缓存里，同一个 JVM
         * 内多个 Spring 测试上下文会串用。HTTP 测试上下文没有注册 SQL 记录插件；如果本测试
         * 复用它的 count 语句，真实执行了 count 也会漏记。每个用例前清空这份测试缓存，
         * 让本上下文的 MyBatis 重新构建语句。仅影响测试，不改变生产配置。
         */
        MyBatisPlusCountCacheAccess.clear();
    }

    /** 只移除当前线程的 SQL 记录，避免污染其他测试。 */
    @AfterEach
    void stopRecorder() {
        sql.stop();
    }

    /** 主表与两条明细一起入库；全部成功后才回填，并按一次主查询加一次批量明细查询恢复完整聚合。 */
    @Test
    void savesWholeAggregateBackfillsMetadataAndReloadsWithTwoSelects() {
        Order order = order("ORD-ONE", 10L, OrderStatus.CREATED);
        long before = System.currentTimeMillis();

        Order saved = orders.save(order);

        long after = System.currentTimeMillis();
        assertSame(order, saved);
        assertTrue(saved.getId() > 0);
        assertEquals(2, saved.getItems().size());
        assertTrue(saved.getItems().get(0).getId() > 0);
        assertTrue(saved.getItems().get(1).getId() > 0);
        assertNotEquals(saved.getItems().get(0).getId(), saved.getItems().get(1).getId());
        assertTrue(saved.getCreatedAt() >= before && saved.getCreatedAt() <= after);
        assertEquals(saved.getCreatedAt(), saved.getUpdatedAt());
        assertEquals(0, saved.getVersion());
        for (OrderItem item : saved.getItems()) {
            assertEquals(saved.getCreatedAt(), item.getCreatedAt());
            assertEquals(saved.getUpdatedAt(), item.getUpdatedAt());
            assertEquals(0, item.getVersion());
        }

        // 直接从数据库核对列值，避免把内存回填误当成 SQL 真正写入。
        assertEquals("CREATED", jdbc.queryForObject(
                "SELECT status FROM orders WHERE id=?", String.class, saved.getId()));
        assertEquals(3998L, jdbc.queryForObject(
                "SELECT amount FROM orders WHERE id=?", Long.class, saved.getId()));
        assertEquals(2, jdbc.queryForObject(
                "SELECT COUNT(*) FROM order_item WHERE order_no=?", Integer.class, "ORD-ONE"));
        assertEquals("  纯棉T恤  ", jdbc.queryForObject(
                "SELECT product_name FROM order_item WHERE order_no=? AND sku_id=?",
                String.class, "ORD-ONE", 8L));

        sql.clear();
        Order loaded = orders.findByOrderNo("ORD-ONE").orElseThrow();
        assertEquals(saved, loaded);
        assertNotSame(saved, loaded);
        assertNotSame(saved.getItems().get(0), loaded.getItems().get(0));
        assertEquals(2, sql.selects().size());
        assertEquals(1, sql.selects().stream().filter(s -> s.contains("from orders")).count());
        assertEquals(1, sql.selects().stream().filter(s -> s.contains("from order_item")).count());
        assertTrue(sql.selects().stream().noneMatch(s -> s.contains(" join ")));
        // 明细按自增主键升序恢复，与创建时的快照顺序一致。
        assertEquals(List.of(8L, 9L), loaded.getItems().stream().map(OrderItem::getSkuId).toList());
    }

    /** 外层事务提交后主表与明细都应真实可见；仓储的写方法本身不开启或提前提交事务。 */
    @Test
    void commitsWholeAggregateWhenOuterTransactionCommits() {
        Order order = order("ORD-COMMIT", 10L, OrderStatus.CREATED);

        transaction().executeWithoutResult(status -> orders.save(order));

        assertTrue(order.getId() > 0);
        assertEquals(1, jdbc.queryForObject(
                "SELECT COUNT(*) FROM orders WHERE order_no=?", Integer.class, "ORD-COMMIT"));
        assertEquals(2, jdbc.queryForObject(
                "SELECT COUNT(*) FROM order_item WHERE order_no=?", Integer.class, "ORD-COMMIT"));
        assertTrue(orders.findByOrderNo("ORD-COMMIT").isPresent());
    }

    /**
     * 主表与第一条明细已执行 INSERT 后，人为让第二条明细失败：外层事务必须把两表全部回滚。
     * 回填只在整个聚合写入成功后进行，所以失败时领域对象也不能留下已落库的假象。
     */
    @Test
    void rollsBackOrderAndAllItemsTogetherWhenLaterItemInsertFails() {
        Order order = order("ORD-ROLLBACK", 10L, OrderStatus.CREATED);
        sql.failOnItemInsert(2);

        RuntimeException failure = assertThrows(RuntimeException.class,
                () -> transaction().executeWithoutResult(status -> orders.save(order)));

        assertTrue(hasCauseMessage(failure, INJECTED_ITEM_INSERT_FAILURE));
        assertTrue(order.getId() == null);
        assertTrue(order.getItems().stream().allMatch(item -> item.getId() == null));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM orders", Integer.class));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM order_item", Integer.class));
    }

    /** 查询不存在返回 empty；非法业务编号在生成 SQL 前报参数错误。 */
    @Test
    void returnsEmptyForMissingOrderAndRejectsInvalidNumbersWithoutSql() {
        assertTrue(orders.findByOrderNo("x".repeat(64)).isEmpty());
        assertEquals(1, sql.selects().size());
        sql.clear();

        for (String invalid : Arrays.asList(null, "", "   ", "x".repeat(65))) {
            BizException error = assertThrows(BizException.class, () -> orders.findByOrderNo(invalid));
            assertEquals(ErrorCode.PARAM_ERROR.getCode(), error.getCode());
        }
        assertTrue(sql.statements().isEmpty());
    }

    /** 只返回当前买家；状态为空不筛选，非空时精确匹配；相等创建时间用 id 倒序稳定分页。 */
    @Test
    void pagesOnlyRequestedBuyerFiltersStatusAndOrdersByCreatedAtThenIdDescending() {
        Order a = saveAt("ORD-A", 10L, OrderStatus.CREATED, 100L);
        Order b = saveAt("ORD-B", 10L, OrderStatus.PAID, 300L);
        Order c = saveAt("ORD-C", 10L, OrderStatus.CREATED, 200L);
        Order d = saveAt("ORD-D", 10L, OrderStatus.CREATED, 300L);
        Order e = saveAt("ORD-E", 20L, OrderStatus.CREATED, 500L);

        PageResult<Order> all = orders.page(10L, 1, 10, null);
        assertEquals(List.of("ORD-D", "ORD-B", "ORD-C", "ORD-A"), orderNos(all));
        assertEquals(4, all.getTotal());
        assertEquals(1, all.getPage());
        assertEquals(10, all.getSize());
        assertTrue(all.getList().stream().allMatch(order -> order.getItems().size() == 2));
        assertEquals(300L, all.getList().getFirst().getCreatedAt());
        assertEquals(List.of("ORD-D", "ORD-C", "ORD-A"), orderNos(orders.page(10L, 1, 10, OrderStatus.CREATED)));
        assertEquals(List.of("ORD-B"), orderNos(orders.page(10L, 1, 10, OrderStatus.PAID)));
        PageResult<Order> cancelled = orders.page(10L, 1, 10, OrderStatus.CANCELLED);
        assertTrue(cancelled.getList().isEmpty());
        assertEquals(0, cancelled.getTotal());
        assertEquals(List.of("ORD-E"), orderNos(orders.page(20L, 1, 10, null)));
        assertEquals(e.getId(), orders.page(20L, 1, 10, null).getList().getFirst().getId());
        assertNotEquals(d.getId(), e.getId());

        sql.clear();
        PageResult<Order> first = orders.page(10L, 1, 2, null);
        assertEquals(List.of("ORD-D", "ORD-B"), orderNos(first));
        assertEquals(4, first.getTotal());
        assertEquals(1, first.getPage());
        assertEquals(2, first.getSize());
        // 一次 count、一次主表分页、一次当前页明细 IN 查询；不逐条订单查明细。
        assertEquals(3, sql.selects().size());
        assertEquals(2, sql.selects().stream().filter(s -> s.contains("from orders")).count());
        assertEquals(1, sql.selects().stream().filter(s -> s.contains("from order_item")).count());
        assertTrue(sql.selects().stream().anyMatch(s -> s.contains("limit")));
        assertTrue(sql.selects().stream().noneMatch(s -> s.contains(" join ")));

        PageResult<Order> second = orders.page(10L, 2, 2, null);
        assertEquals(List.of("ORD-C", "ORD-A"), orderNos(second));
        assertEquals(4, second.getTotal());
        assertEquals(2, second.getPage());
        PageResult<Order> beyond = orders.page(10L, 3, 2, null);
        assertTrue(beyond.getList().isEmpty());
        assertEquals(4, beyond.getTotal());
        assertEquals(3, beyond.getPage());
        PageResult<Order> farBeyond = orders.page(10L, Integer.MAX_VALUE, 100, null);
        assertTrue(farBeyond.getList().isEmpty());
        assertEquals(4, farBeyond.getTotal());
        assertEquals(Integer.MAX_VALUE, farBeyond.getPage());
        assertEquals(100, farBeyond.getSize());
        assertTrue(orders.page(10L, 1, 100, null).getList().size() == 4);
        assertNotEquals(a.getId(), b.getId());
        assertNotEquals(b.getId(), c.getId());
    }

    /** 买家/页码/页大小边界在访问 Mapper 前拒绝，只有当前页订单明细被读取。 */
    @Test
    void validatesPageArgumentsWithoutSqlAndDoesNotReadItemsForEmptyPage() {
        saveAt("ORD-1", 10L, OrderStatus.CREATED, 100L);
        sql.clear();

        for (Long buyerId : Arrays.asList(null, 0L, -1L)) {
            assertCode(ErrorCode.PARAM_ERROR, () -> orders.page(buyerId, 1, 10, null));
        }
        for (int page : new int[]{0, -1}) {
            assertCode(ErrorCode.PARAM_ERROR, () -> orders.page(10L, page, 10, null));
        }
        for (int size : new int[]{0, -1, 101}) {
            assertCode(ErrorCode.PARAM_ERROR, () -> orders.page(10L, 1, size, null));
        }
        assertTrue(sql.statements().isEmpty());

        sql.clear();
        PageResult<Order> empty = orders.page(10L, 2, 10, null);
        assertTrue(empty.getList().isEmpty());
        assertEquals(1, empty.getTotal());
        // 超出末页时 MyBatis-Plus 分页插件在 count 后直接返回空页，不再执行主表查询或明细查询。
        assertEquals(1, sql.selects().size());
        assertTrue(sql.selects().getFirst().contains("count"));
        assertTrue(sql.selects().stream().noneMatch(s -> s.contains("from order_item")));
    }

    /** 数据库唯一约束冲突必须原样抛出；失败发生在明细插入前，不留下第二组明细。 */
    @Test
    void propagatesUniqueOrderNumberConflictWithoutMaskingIt() {
        orders.save(order("ORD-DUP", 10L, OrderStatus.CREATED));

        assertThrows(DataIntegrityViolationException.class,
                () -> orders.save(order("ORD-DUP", 11L, OrderStatus.CREATED)));

        assertEquals(1, jdbc.queryForObject(
                "SELECT COUNT(*) FROM orders WHERE order_no=?", Integer.class, "ORD-DUP"));
        assertEquals(2, jdbc.queryForObject(
                "SELECT COUNT(*) FROM order_item WHERE order_no=?", Integer.class, "ORD-DUP"));
    }

    /** 损坏状态或主表存在但明细丢失都明确报 500，不返回不完整聚合。 */
    @Test
    void rejectsCorruptStatusAndMissingItemsOnRead() {
        Order saved = orders.save(order("ORD-BAD", 10L, OrderStatus.CREATED));
        jdbc.update("UPDATE orders SET status='UNKNOWN' WHERE id=?", saved.getId());
        assertCode(ErrorCode.INTERNAL_ERROR, () -> orders.findByOrderNo("ORD-BAD"));

        jdbc.update("UPDATE orders SET status='CREATED' WHERE id=?", saved.getId());
        jdbc.update("DELETE FROM order_item WHERE order_no=?", "ORD-BAD");
        assertEquals(0, jdbc.queryForObject(
                "SELECT COUNT(*) FROM order_item WHERE order_no=?", Integer.class, "ORD-BAD"));
        assertCode(ErrorCode.INTERNAL_ERROR, () -> orders.findByOrderNo("ORD-BAD"));
    }

    /** 非法的聚合或未满足金额不变量在生成 SQL 前被拒绝，不能写入半条订单。 */
    @Test
    void rejectsInvalidAggregatesBeforeAnySql() {
        List<Order> invalidOrders = new ArrayList<>();
        Order withId = order("ORD-ID", 10L, OrderStatus.CREATED);
        withId.setId(1L);
        invalidOrders.add(withId);
        Order noBuyer = order("ORD-BUYER", 10L, OrderStatus.CREATED);
        noBuyer.setBuyerId(null);
        invalidOrders.add(noBuyer);
        Order noItems = order("ORD-NOITEM", 10L, OrderStatus.CREATED);
        noItems.setItems(null);
        invalidOrders.add(noItems);
        Order wrongItemOrderNo = order("ORD-WRONG", 10L, OrderStatus.CREATED);
        wrongItemOrderNo.getItems().getFirst().setOrderNo("ORD-OTHER");
        invalidOrders.add(wrongItemOrderNo);
        Order wrongTotal = order("ORD-TOTAL", 10L, OrderStatus.CREATED);
        wrongTotal.setAmount(3997L);
        invalidOrders.add(wrongTotal);
        Order wrongItemAmount = order("ORD-ITEMTOTAL", 10L, OrderStatus.CREATED);
        wrongItemAmount.getItems().getFirst().setAmount(1L);
        invalidOrders.add(wrongItemAmount);
        Order overflow = order("ORD-OVERFLOW", 10L, OrderStatus.CREATED);
        OrderItem overflowItem = overflow.getItems().getFirst();
        overflowItem.setPrice(Long.MAX_VALUE);
        overflowItem.setQuantity(2);
        overflowItem.setAmount(Long.MAX_VALUE);
        overflow.setAmount(Long.MAX_VALUE);
        invalidOrders.add(overflow);
        Order tooLongName = order("ORD-NAME", 10L, OrderStatus.CREATED);
        tooLongName.getItems().getFirst().setProductName("x".repeat(129));
        invalidOrders.add(tooLongName);
        Order tooLongNo = order("x".repeat(65), 10L, OrderStatus.CREATED);
        invalidOrders.add(tooLongNo);

        for (Order invalid : invalidOrders) {
            assertCode(ErrorCode.PARAM_ERROR, () -> orders.save(invalid));
        }
        assertTrue(sql.statements().isEmpty());
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM orders", Integer.class));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM order_item", Integer.class));
    }

    /** CREATED 只能成功流转一次；版本和更新时间变化，第二次调用返回 false 且不重复累加。 */
    @Test
    void marksCreatedOrderPaidExactlyOnce() {
        Order saved = orders.save(order("ORD-MARK", 10L, OrderStatus.CREATED));
        long before = System.currentTimeMillis();

        assertTrue(orders.markPaidIfCreated("ORD-MARK"));

        long after = System.currentTimeMillis();
        Order paid = orders.findByOrderNo("ORD-MARK").orElseThrow();
        assertEquals(OrderStatus.PAID, paid.getStatus());
        assertEquals(1, paid.getVersion());
        assertEquals(saved.getCreatedAt(), paid.getCreatedAt());
        assertTrue(paid.getUpdatedAt() >= before && paid.getUpdatedAt() <= after);
        assertTrue(paid.getUpdatedAt() >= paid.getCreatedAt());
        Order snapshot = orders.findByOrderNo("ORD-MARK").orElseThrow();
        assertFalse(orders.markPaidIfCreated("ORD-MARK"));
        Order afterSecondCall = orders.findByOrderNo("ORD-MARK").orElseThrow();
        assertEquals(1, afterSecondCall.getVersion());
        assertEquals(snapshot.getUpdatedAt(), afterSecondCall.getUpdatedAt());
        assertEquals(OrderStatus.PAID, afterSecondCall.getStatus());
    }

    /** 非 CREATED 状态、不存在的订单都返回 false 且不变；非法编号不生成 UPDATE。 */
    @Test
    void doesNotTouchNonCreatedOrMissingOrdersAndRejectsInvalidNumbers() {
        orders.save(order("ORD-PAID", 10L, OrderStatus.PAID));
        orders.save(order("ORD-CANCEL", 10L, OrderStatus.CANCELLED));

        assertFalse(orders.markPaidIfCreated("ORD-PAID"));
        assertFalse(orders.markPaidIfCreated("ORD-CANCEL"));
        assertFalse(orders.markPaidIfCreated("ORD-MISSING"));
        assertEquals(OrderStatus.PAID, orders.findByOrderNo("ORD-PAID").orElseThrow().getStatus());
        assertEquals(OrderStatus.CANCELLED, orders.findByOrderNo("ORD-CANCEL").orElseThrow().getStatus());
        assertEquals(0, orders.findByOrderNo("ORD-PAID").orElseThrow().getVersion());
        assertEquals(0, orders.findByOrderNo("ORD-CANCEL").orElseThrow().getVersion());

        sql.clear();
        for (String invalid : Arrays.asList(null, "", "   ", "x".repeat(65))) {
            assertCode(ErrorCode.PARAM_ERROR, () -> orders.markPaidIfCreated(invalid));
        }
        assertTrue(sql.statements().isEmpty());
    }

    private Order saveAt(String orderNo, long buyerId, OrderStatus status, long createdAt) {
        Order saved = orders.save(order(orderNo, buyerId, status));
        jdbc.update("UPDATE orders SET created_at=? WHERE id=?", createdAt, saved.getId());
        return saved;
    }

    /** 固定两条快照明细，覆盖零金额、千分金额、数量和商品名保留空白。 */
    private Order order(String orderNo, long buyerId, OrderStatus status) {
        OrderItem first = item(orderNo, 8L, "  纯棉T恤  ", 1999L, 2);
        OrderItem second = item(orderNo, 9L, "袜子", 0L, 3);
        Order order = new Order();
        order.setOrderNo(orderNo);
        order.setBuyerId(buyerId);
        order.setStatus(status);
        order.setItems(new ArrayList<>(List.of(first, second)));
        order.setAmount(3998L);
        return order;
    }

    private OrderItem item(String orderNo, long skuId, String name, long price, int quantity) {
        OrderItem item = new OrderItem();
        item.setOrderNo(orderNo);
        item.setSkuId(skuId);
        item.setProductName(name);
        item.setPrice(price);
        item.setQuantity(quantity);
        item.setAmount(price * quantity);
        return item;
    }

    private List<String> orderNos(PageResult<Order> page) {
        return page.getList().stream().map(Order::getOrderNo).toList();
    }

    /** 每次调用都为本次仓储操作开启并提交/回滚一个真实 Spring 事务。 */
    private TransactionTemplate transaction() {
        return new TransactionTemplate(transactionManager);
    }

    /** 沿异常原因链核对测试注入标记，兼容 MyBatis 对 Mapper 调用异常的包装。 */
    private boolean hasCauseMessage(Throwable failure, String expected) {
        for (Throwable current = failure; current != null; current = current.getCause()) {
            if (expected.equals(current.getMessage())) {
                return true;
            }
        }
        return false;
    }

    private void assertCode(ErrorCode expected, Runnable action) {
        assertEquals(expected.getCode(), assertThrows(BizException.class, action::run).getCode());
    }

    /** 只在本测试上下文注册 SQL 记录插件，生产配置保持不变。 */
    @TestConfiguration(proxyBeanMethods = false)
    static class SqlCaptureConfiguration {
        @Bean
        SqlRecorder sqlRecorder() {
            return new SqlRecorder();
        }
    }

    /** 只为测试提供受保护的 MyBatis-Plus 静态 count 语句缓存清理入口，不实例化。 */
    private static final class MyBatisPlusCountCacheAccess extends PaginationInnerInterceptor {
        private static void clear() {
            countMsCache.clear();
        }
    }

    /** 记录实际 prepare 的 SQL，不记录绑定值；记录窗口由各测试显式开启和关闭。 */
    @Intercepts(@Signature(type = StatementHandler.class, method = "prepare", args = {Connection.class, Integer.class}))
    static class SqlRecorder implements Interceptor {
        private static final ThreadLocal<List<String>> STATEMENTS = new ThreadLocal<>();
        private static final ThreadLocal<Integer> FAIL_ON_ITEM_INSERT = new ThreadLocal<>();
        private static final ThreadLocal<Integer> ITEM_INSERT_ATTEMPTS = new ThreadLocal<>();

        @Override
        public Object intercept(Invocation invocation) throws Throwable {
            StatementHandler handler = (StatementHandler) invocation.getTarget();
            String sql = handler.getBoundSql().getSql().replaceAll("\\s+", " ").trim().toLowerCase(Locale.ROOT);
            List<String> active = STATEMENTS.get();
            if (active != null) {
                active.add(sql);
            }
            Integer failAt = FAIL_ON_ITEM_INSERT.get();
            if (failAt != null && sql.startsWith("insert into order_item")) {
                int attempt = ITEM_INSERT_ATTEMPTS.get() == null ? 1 : ITEM_INSERT_ATTEMPTS.get() + 1;
                ITEM_INSERT_ATTEMPTS.set(attempt);
                if (attempt == failAt) {
                    // 在第二条明细真正执行前失败，第一条明细此时已经执行过 INSERT。
                    throw new IllegalStateException(INJECTED_ITEM_INSERT_FAILURE);
                }
            }
            return invocation.proceed();
        }

        List<String> statements() {
            List<String> active = STATEMENTS.get();
            return active == null ? List.of() : List.copyOf(active);
        }

        List<String> selects() {
            return statements().stream().filter(sql -> sql.startsWith("select ")).toList();
        }

        void clear() {
            STATEMENTS.set(new ArrayList<>());
        }

        /** 让当前线程的第 ordinal 次 order_item INSERT 在执行前抛异常。 */
        void failOnItemInsert(int ordinal) {
            FAIL_ON_ITEM_INSERT.set(ordinal);
            ITEM_INSERT_ATTEMPTS.set(0);
        }

        void stop() {
            STATEMENTS.remove();
            FAIL_ON_ITEM_INSERT.remove();
            ITEM_INSERT_ATTEMPTS.remove();
        }
    }
}
