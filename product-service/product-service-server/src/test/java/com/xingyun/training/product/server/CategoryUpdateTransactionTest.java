package com.xingyun.training.product.server;

import com.xingyun.training.product.application.facade.cmd.CategoryCmdFacade;
import com.xingyun.training.product.application.security.UserContext;
import com.xingyun.training.product.client.request.CategoryUpdateRequest;
import com.xingyun.training.product.client.response.CategoryResponse;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.common.model.LoginUser;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.domain.service.CategoryDomainService;
import com.xingyun.training.product.infrastructure.db.repository.CategoryRepositoryImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Comparator;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doAnswer;

/**
 * 通过真实 Spring Cmd 代理验证 H2 提交与回滚；测试方法不使用 @Transactional。
 * 仅在指定写入后注入故障，实际读取、写入和事务管理均使用真实实现。
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:category_update_transaction_test;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE",
        "spring.cloud.nacos.discovery.enabled=false"
})
class CategoryUpdateTransactionTest {

    /** 注入 Spring 代理，而不是 new 出来的 Cmd 对象。 */
    @Autowired
    private CategoryCmdFacade cmd;

    /** Spy 默认执行真实仓储，只在回滚测试中对第二次写入完成后注入异常。 */
    @SpyBean
    private CategoryRepositoryImpl repository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Category clothing;
    private Category digital;
    private Category tops;
    private Category tshirt;
    private Category deepChild;
    private Category newParent;

    /** 测试数据在用例事务外保存，后续失败不能把准备数据一起回滚而误判通过。 */
    @BeforeEach
    void setUp() {
        UserContext.clear();
        jdbcTemplate.update("DELETE FROM category");
        clothing = save("服装", null);
        digital = save("数码", null);
        tops = save("上衣", clothing);
        tshirt = save("T恤", tops);
        deepChild = save("短袖T恤", tshirt);
        newParent = save("配件", digital);
        UserContext.set(new LoginUser(101L, 101L, "SELLER", "测试卖家"));
    }

    /** 不靠测试事务清理，显式移除本测试独立数据库中的数据及登录态。 */
    @AfterEach
    void tearDown() {
        UserContext.clear();
        jdbcTemplate.update("DELETE FROM category");
    }

    /** 成功调用结束后，其他读取能够看到目标和两代子孙全部提交的新层级。 */
    @Test
    void commitsEntireMovedSubtree() {
        // Arrange：确认测试不处于外层事务，Cmd 必须自己创建业务事务。
        assertTrue(AopUtils.isAopProxy(cmd));
        assertFalse(TransactionSynchronizationManager.isActualTransactionActive());
        Category originalRoot = loaded(clothing.getId());
        CategoryUpdateRequest request = moveTo(newParent.getId());
        request.setName(" 新上衣 ");

        // Act：目标由二级变三级，子孙分别变成四级和五级。
        CategoryResponse response = cmd.update(tops.getId(), request);

        // Assert：方法返回后已不在业务事务中，重新读取到真实提交的数据。
        assertFalse(TransactionSynchronizationManager.isActualTransactionActive());
        assertEquals("新上衣", response.getName());
        assertEquals(newParent.getId(), response.getParentId());
        assertEquals(3, response.getLevel());
        assertEquals(3, loaded(tops.getId()).getLevel());
        assertEquals(4, loaded(tshirt.getId()).getLevel());
        assertEquals(5, loaded(deepChild.getId()).getLevel());
        assertEquals(tops.getId(), loaded(tshirt.getId()).getParentId());
        assertEquals(tshirt.getId(), loaded(deepChild.getId()).getParentId());
        assertEquals(originalRoot, loaded(clothing.getId()));
    }

    /** 移到顶级也必须在数据库中同步子孙层级，而不改它们原来的父编号。 */
    @Test
    void commitsMoveToRoot() {
        // Arrange：明确传 0，不使用 null 表达顶级。
        CategoryUpdateRequest request = moveTo(0L);

        // Act：所有受影响节点上移一级。
        cmd.update(tops.getId(), request);

        // Assert：事务已完成后重新查询，检查真实数据库结果。
        assertEquals(0L, loaded(tops.getId()).getParentId());
        assertEquals(1, loaded(tops.getId()).getLevel());
        assertEquals(2, loaded(tshirt.getId()).getLevel());
        assertEquals(3, loaded(deepChild.getId()).getLevel());
        assertEquals(tops.getId(), loaded(tshirt.getId()).getParentId());
    }

    /** 禁用目标只改目标状态，不隐式禁用子孙，也不因未传 parentId 校验旧父启用。 */
    @Test
    void commitsBasicInfoWithoutCascadingStatus() {
        // Arrange：旧父禁用不应阻止省略父编号的基础信息修改。
        repository.update(clothing.getId(), category -> category.setStatus(CommonStatus.DISABLED));
        CategoryUpdateRequest request = new CategoryUpdateRequest();
        request.setName(" 新上衣 ");
        request.setSort(0);
        request.setStatus(0);

        // Act：只更新目标三个基础字段。
        cmd.update(tops.getId(), request);

        // Assert：子孙仍启用，结构和层级不变。
        Category loaded = loaded(tops.getId());
        assertEquals("新上衣", loaded.getName());
        assertEquals(0, loaded.getSort());
        assertEquals(CommonStatus.DISABLED, loaded.getStatus());
        assertEquals(clothing.getId(), loaded.getParentId());
        assertEquals(CommonStatus.ENABLED, loaded(tshirt.getId()).getStatus());
        assertEquals(CommonStatus.ENABLED, loaded(deepChild.getId()).getStatus());
    }

    /** 第二条真实更新已执行后抛异常，整个移动必须回滚到操作前的完整数据。 */
    @Test
    void rollsBackTargetAndDescendantsWhenSecondWriteFails() {
        // Arrange：先保存事务外的完整快照，包含所有时间与版本字段。
        assertFalse(TransactionSynchronizationManager.isActualTransactionActive());
        List<Category> before = snapshot();
        AtomicInteger completedWrites = new AtomicInteger();
        AtomicBoolean observedBothWrites = new AtomicBoolean();
        BizException failure = new BizException(ErrorCode.INTERNAL_ERROR, "测试注入：第二条更新后失败");
        doAnswer(invocation -> {
            assertTrue(TransactionSynchronizationManager.isActualTransactionActive());
            invocation.callRealMethod();
            if (completedWrites.incrementAndGet() == 2) {
                // 事务内直接查真实数据库，证明异常发生前目标和第一个子孙确实已经被改过。
                boolean targetWritten = loaded(tops.getId()).getLevel() == 3
                        && loaded(tops.getId()).getParentId().equals(newParent.getId());
                boolean childWritten = loaded(tshirt.getId()).getLevel() == 4;
                observedBothWrites.set(targetWritten && childWritten);
                throw failure;
            }
            return null;
        }).when(repository).update(anyLong(), any());
        CategoryUpdateRequest request = moveTo(newParent.getId());
        request.setName("不应保留的名称");

        // Act：通过真实代理执行，异常退出 Cmd 时由 Spring 结束并回滚事务。
        BizException actual = assertThrows(BizException.class, () -> cmd.update(tops.getId(), request));

        // Assert：不是“根本没写入”造成的假通过；事务结束后重新查询，所有字段恢复原值。
        assertSame(failure, actual);
        assertEquals(2, completedWrites.get());
        assertTrue(observedBothWrites.get());
        assertFalse(TransactionSynchronizationManager.isActualTransactionActive());
        assertEquals(before, snapshot());
    }

    /** 用领域规则和真实仓储新增，编号由数据库生成，不假设自增起点。 */
    private Category save(String name, Category parent) {
        return repository.save(CategoryDomainService.create(name, parent, 5));
    }

    /** 直接重新读取数据库，不复用之前保存的对象引用。 */
    private Category loaded(Long id) {
        return repository.findById(id).orElseThrow(() -> new AssertionError("类目缺失：" + id));
    }

    /** 按编号稳定排序，便于逐字段比较整个类目表的事务前后结果。 */
    private List<Category> snapshot() {
        return repository.findAll().stream().sorted(Comparator.comparing(Category::getId)).toList();
    }

    /** 创建只改变父编号的请求，其余字段默认保持原值。 */
    private CategoryUpdateRequest moveTo(Long parentId) {
        CategoryUpdateRequest request = new CategoryUpdateRequest();
        request.setParentId(parentId);
        return request;
    }
}
