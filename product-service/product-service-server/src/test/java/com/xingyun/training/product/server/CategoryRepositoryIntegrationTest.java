package com.xingyun.training.product.server;

import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.domain.aggregate.category.repository.CategoryRepository;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.domain.model.BaseEntity;
import com.xingyun.training.product.domain.service.CategoryDomainService;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;

/**
 * 使用真实 H2 数据库验证类目仓储。
 *
 * @author 令小刚
 * @date 2026-12-16
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:category_repository_test;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE",
        "spring.cloud.nacos.discovery.enabled=false"
})
@Transactional
class CategoryRepositoryIntegrationTest {

    /** 注入真实仓储实现，不适用 Mock */
    @Autowired
    private CategoryRepository categoryRepository;

    /** 用于直接检查数据库中的实际记录 */
    @Autowired
    private JdbcTemplate jdbcTemplate;

    /**
     *  验证新增、主键回填，以及保存后的完整读取。
     */
    @Test
    void saveAndFindById() {
        // Arrange: 通过领域规则构造顶级类目，此时还没有数据库编号
        Category category =
                CategoryDomainService.create("服装", null, 5);
        long beforeSave = System.currentTimeMillis();

        // Act: 保存到真实 H2 数据库
        Category saved = categoryRepository.save(category);
        long afterSave = System.currentTimeMillis();

        // Assert: 数据库生成的编号已经回填
        assertNotNull(saved.getId());
        assertTrue(saved.getId() > 0);
        assertEquals(saved.getId(), category.getId());

        // Assert: 新增时间、更新时间和初始版本设置
        assertNotNull(saved.getCreatedAt());
        assertEquals(saved.getCreatedAt(), saved.getUpdatedAt());
        assertTrue(saved.getCreatedAt() >= beforeSave);
        assertTrue(saved.getCreatedAt() <= afterSave);
        assertEquals(BaseEntity.INITIAL_VERSION, saved.getVersion());

        // Assert：直接查询数据库，确认记录确实存在且状态保存为整数
        Integer storedStatus = jdbcTemplate.queryForObject(
                "SELECT status FROM category WHERE id = ?",
                Integer.class,
                saved.getId()
        );
        assertEquals(1, storedStatus);

        // Act：通过仓储重新读取，查不到则使测试失败
        Category loaded = categoryRepository.findById(saved.getId())
                .orElseThrow(() ->
                        new AssertionError("保存成功后未能按编号查到类目"));

        // Assert：检查读取出的全部字段
        assertEquals(saved.getId(), loaded.getId());
        assertEquals("服装", loaded.getName());
        assertEquals(0L, loaded.getParentId());
        assertEquals(1, loaded.getLevel());
        assertEquals(5, loaded.getSort());
        assertEquals(CommonStatus.ENABLED, loaded.getStatus());
        assertEquals(saved.getCreatedAt(), loaded.getCreatedAt());
        assertEquals(saved.getUpdatedAt(), loaded.getUpdatedAt());
        assertEquals(BaseEntity.INITIAL_VERSION, loaded.getVersion());

    }

    /**
     * 验证不存在的编号返回空 Optional,而不是虚构一个对象。
     */
    @Test
    void findByIdReturnsEmptyWhenMissing() {
        // Arrange: 数据库自增编号为正数，使用 -1 表示不存在的编号
        Long missingId = -1L;

        // Act + Assert: 仓储返回 Optional.empty()
        assertTrue(categoryRepository.findById(missingId).isEmpty());
    }

    /**
     * 在同一父类目下，已存在的名称应被识别
     */
    @Test
    void existsSiblingNameFindsMatchingName() {
        // Arrange: 保存一个顶级类目
        Category category = CategoryDomainService.create("服装", null, 0);
        categoryRepository.save(category);

        // Act: 检查顶级下是否已有“服装”
        boolean exists =
                categoryRepository.existsSiblingName(0L, "服装", null);

        // Assert: 已有名称返回 true，未使用的名称返回 false
        assertTrue(exists);
        assertFalse(categoryRepository.existsSiblingName(0L, "数码", null));
    }

    /**
     * 不同父类目下可以使用相同名称（不算冲突）
     */
    @Test
    void existsSiblingNameOnlyChecksSameParent() {
        // Arrange: 创建两个父类目
        Category clothing = categoryRepository.save(
                CategoryDomainService.create("服装", null, 0));
        Category digital = categoryRepository.save(
                CategoryDomainService.create("数码", null, 0));

        // Arrange: 只在“服装”下面新增“配件”
        Category accessories =
                CategoryDomainService.create("配件", clothing, 0);
        categoryRepository.save(accessories);

        // Act + Assert:“服装”下已存在，“数码”下还不存在
        assertTrue(categoryRepository.existsSiblingName(
                clothing.getId(), "配件", null));
        assertFalse(categoryRepository.existsSiblingName(
                digital.getId(), "配件", null));

        // Act：在“数码”下面也保存一个“配件”
                Category digitalAccessories = categoryRepository.save(
                        CategoryDomainService.create("配件", digital, 0));

        // Assert：不同父编号的同名记录允许成功插入
                assertNotNull(digitalAccessories.getId());
                assertEquals(digital.getId(), digitalAccessories.getParentId());
    }

    /**
     * 修改时排除自身，但仍能发现其他记录的名称。
     */
    @Test
    void existsSiblingNameExcludesCurrentCategory() {
        // Arrange：保存两个顶级类目
        Category clothing = categoryRepository.save(
                CategoryDomainService.create("服装", null, 0));
        Category digital = categoryRepository.save(
                CategoryDomainService.create("数码", null, 0));

        // Act + Assert：检查原名称并排除自己，不算重名
        assertFalse(categoryRepository.existsSiblingName(
                0L, "服装", clothing.getId()));

        // Act + Assert：尝试改成另一条记录的名称，仍算重名
        assertTrue(categoryRepository.existsSiblingName(
                0L, "数码", clothing.getId()));
    }

    /**
     * 不经过业务查重直接保存重复数据，数据库仍应拒绝
     */
    @Test
    void databaseRejectsDuplicateSiblingName() {
        // Arrange:先保存一个顶级“服装”
        Category original = categoryRepository.save(
                CategoryDomainService.create("服装", null, 0)
        );

        // Arrange：准备相同父编号、相同名称的另一个新类目
        Category duplicate =
                CategoryDomainService.create("服装", null, 5);

        // Act + Assert: 直接保存，验证数据库唯一约束，而不是业务预查
        assertThrows(
                DuplicateKeyException.class,
                () -> categoryRepository.save(duplicate)
        );

        // Assert: 失败后，原记录仍然存在且内容不变
        Category loaded = categoryRepository.findById(original.getId())
                .orElseThrow(() -> new AssertionError("原类目不应该丢失"));
        assertEquals("服装", loaded.getName());
        assertEquals(0, loaded.getSort());

        // Assert：数据库中同级同名记录仍然只有一条
        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM category WHERE parent_id = ? AND name = ?",
                Long.class,
                0L,
                "服装"
        );
        assertEquals(1L, count);
    }

    /** 没有类目时返回空列表，而不是 null */
    @Test
    void findAllReturnsEmptyListWhenNoCategories() {
        // Arrange: 明确准备空表，不依赖其他测试是否执行
        // 注意：当前测试类已经有 @Transactional，测试结束后这些修改会回滚
        jdbcTemplate.update("DELETE FROM category");

        // Act: 通过真实仓储查询
        List<Category> categories = categoryRepository.findAll();

        // Assert: 调用方可以直接遍历空列表，不需要额外处理 null
        assertNotNull(categories);
        assertTrue(categories.isEmpty());
    }

    /** 读到全部结点，并正确转换字段 */
    @Test
    void findAllReturnsCategories() {

        // Arrange: 准备独立数据，避免受到已有的记录影响
        jdbcTemplate.update("DELETE FROM category");

        // 保存顶级类目，并取得数据库生成的真实编号。
        Category root = categoryRepository.save(
                CategoryDomainService.create("服装", null, 3)
        );

        // 根据已经保存的父对象构造子节点，不假设父编号一定为 1
        Category child = CategoryDomainService.create("上衣", root, 5);

        // 准备禁用数据，验证 finaAll 不会擅自过滤禁用类目
        child.setStatus(CommonStatus.DISABLED);
        categoryRepository.save(child);

        // Act: 查询全部类目
        List<Category> categories = categoryRepository.findAll();

        // Assert: 父节点和子结点都应返回
        assertEquals(2, categories.size());

        // 按照编号寻找结点，不依赖数据库默认返回顺序
        Category loadedRoot = categories.stream()
                .filter(category -> root.getId().equals(category.getId()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("未查询到顶级类目"));

        Category loadedChild = categories.stream()
                .filter(category -> child.getId().equals(category.getId()))
                .findFirst()
                .orElseThrow(() -> new ArithmeticException("未查询到子类目"));

        // Assert：顶级类目的关键字段正确。
        assertEquals("服装", loadedRoot.getName());
        assertEquals(0L, loadedRoot.getParentId());
        assertEquals(1, loadedRoot.getLevel());
        assertEquals(3, loadedRoot.getSort());
        assertEquals(CommonStatus.ENABLED, loadedRoot.getStatus());

        // Assert：子节点保留正确的父编号、层级、排序和禁用状态。
        assertEquals("上衣", loadedChild.getName());
        assertEquals(root.getId(), loadedChild.getParentId());
        assertEquals(2, loadedChild.getLevel());
        assertEquals(5, loadedChild.getSort());
        assertEquals(CommonStatus.DISABLED, loadedChild.getStatus());
    }
}
