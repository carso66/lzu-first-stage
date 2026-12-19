package com.xingyun.training.product.server;

import com.xingyun.training.product.application.facade.cmd.CategoryCmdFacade;
import com.xingyun.training.product.client.request.CategoryCreateRequest;
import com.xingyun.training.product.client.request.CategoryUpdateRequest;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.domain.model.category.Category;
import com.xingyun.training.product.domain.repository.CategoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * <p> @description 类目并发写测试：交换父级/移动父子/禁用父级交错，最终树不成环且可达。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@SpringBootTest
class CategoryConcurrencyIntegrationTest {

    @Autowired
    private CategoryCmdFacade categoryCmdFacade;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void cleanTables() {
        jdbcTemplate.update("DELETE FROM sku");
        jdbcTemplate.update("DELETE FROM product");
        jdbcTemplate.update("DELETE FROM attribute_template");
        jdbcTemplate.update("DELETE FROM category");
    }

    @Test
    void concurrentParentSwapNeverCreatesCycle() throws Exception {
        Long a = create("根A", 0L);
        Long b = create("根B", 0L);

        runConcurrently(
                () -> move(a, b),
                () -> move(b, a));

        assertAcyclicAndReachable(a, b);
    }

    @Test
    void concurrentParentChildMoveNeverLosesNodesOrCreatesCycle() throws Exception {
        Long a = create("根A", 0L);
        Long b = create("子B", a);
        Long c = create("孙C", b);

        runConcurrently(
                () -> move(a, c),
                () -> move(c, 0L));

        assertAcyclicAndReachable(a, b, c);
    }

    @Test
    void concurrentMoveAndDisableParentNeverLeavesDisabledParent() throws Exception {
        Long a = create("根A", 0L);
        Long b = create("根B", 0L);

        runConcurrently(
                () -> move(b, a),
                () -> disable(a));

        Map<Long, Category> byId = allById();
        if (Long.valueOf(a).equals(byId.get(b).getParentId())) {
            assertEquals(CommonStatus.ENABLED, byId.get(a).getStatus());
        }
        assertAcyclicAndReachable(a, b);
    }

    private void runConcurrently(Runnable first, Runnable second) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            Future<?> f1 = pool.submit(() -> {
                ready.countDown();
                await(start);
                first.run();
            });
            Future<?> f2 = pool.submit(() -> {
                ready.countDown();
                await(start);
                second.run();
            });
            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();
            f1.get(20, TimeUnit.SECONDS);
            f2.get(20, TimeUnit.SECONDS);
        } finally {
            pool.shutdownNow();
        }
    }

    private void await(CountDownLatch latch) {
        try {
            latch.await(5, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void move(Long id, Long newParentId) {
        CategoryUpdateRequest request = new CategoryUpdateRequest();
        request.setParentId(newParentId);
        try {
            categoryCmdFacade.update(id, request);
        } catch (BizException e) {
            if (e.getCode() != ProductServiceErrorCode.CATEGORY_CYCLE.getCode()) {
                throw e;
            }
        }
    }

    private void disable(Long id) {
        CategoryUpdateRequest request = new CategoryUpdateRequest();
        request.setStatus(CommonStatus.DISABLED.getCode());
        try {
            categoryCmdFacade.update(id, request);
        } catch (BizException e) {
            if (e.getCode() != ProductServiceErrorCode.PARAM_ERROR.getCode()) {
                throw e;
            }
        }
    }

    private void assertAcyclicAndReachable(Long... expectedIds) {
        Map<Long, Category> byId = allById();
        for (Long id : expectedIds) {
            assertTrue(byId.containsKey(id), "节点不应从树中消失: " + id);
            Long current = id;
            for (int steps = 0; current != null && current != 0L; steps++) {
                assertTrue(steps <= byId.size(), "发现类目环: " + id);
                Category node = byId.get(current);
                assertTrue(node != null, "父链断裂: " + id);
                current = node.getParentId();
            }
        }
    }

    private Map<Long, Category> allById() {
        List<Category> all = categoryRepository.findAll();
        return all.stream().collect(Collectors.toMap(Category::getId, Function.identity()));
    }

    private Long create(String name, Long parentId) {
        CategoryCreateRequest request = new CategoryCreateRequest();
        request.setName(name);
        request.setParentId(parentId);
        return categoryCmdFacade.create(request).getId();
    }
}
