package com.xingyun.training.product.server;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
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
import java.util.concurrent.atomic.AtomicBoolean;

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

    /** 只更新名称时，真实数据库中的其他业务字段和受保护元数据保持不变。 */
    @Test
    void updateNamePreservesOtherFieldsAndManagedMetadata() {
        // Arrange：使用固定旧时间和非零版本，避免测试因两次操作在同一毫秒而误通过。
        Category saved = categoryRepository.save(CategoryDomainService.create("服装", null, 5));
        jdbcTemplate.update("UPDATE category SET created_at = ?, updated_at = ?, version = ? WHERE id = ?",
                1000L, 2000L, 7, saved.getId());
        Category before = loadedCategory(saved.getId());
        long beforeUpdate = System.currentTimeMillis();

        // Act：领域服务处理名称去空格；仓储只处理差异和持久化。
        categoryRepository.update(saved.getId(), category -> {
            CategoryDomainService.updateBasicInfo(category, " 新服装 ", null, null);
            category.setId(999999L);
            category.setCreatedAt(999L);
            category.setUpdatedAt(999L);
            category.setVersion(999);
        });
        long afterUpdate = System.currentTimeMillis();

        // Assert：重新查库，确认名称与仓储生成的更新时间发生变化，其他字段完全保留。
        Category loaded = loadedCategory(saved.getId());
        assertTrue(loaded.getUpdatedAt() >= beforeUpdate && loaded.getUpdatedAt() <= afterUpdate);
        before.setName("新服装");
        before.setUpdatedAt(loaded.getUpdatedAt());
        assertEquals(before, loaded);
        assertTrue(categoryRepository.findById(999999L).isEmpty());
    }

    /** 一次修改所有业务字段，并验证 parentId=0、sort=0、status=0 都真正落库。 */
    @Test
    void updatePersistsAllBusinessFieldsIncludingZeroValues() {
        // Arrange：先保存根节点和二级类目，真实读取到的旧值均不是目标值。
        Category root = categoryRepository.save(CategoryDomainService.create("服装", null, 0));
        Category child = categoryRepository.save(CategoryDomainService.create("上衣", root, 5));

        // Act：本测试只验证持久化能力；完整移动规则及子孙编排在其他层测试。
        categoryRepository.update(child.getId(), category -> {
            category.setParentId(0L);
            category.setLevel(1);
            CategoryDomainService.updateBasicInfo(category, " 新上衣 ", 0, CommonStatus.DISABLED);
        });

        // Assert：既检查领域转换结果，也直接检查数据库中的禁用整数值。
        Category loaded = loadedCategory(child.getId());
        assertEquals(0L, loaded.getParentId());
        assertEquals(1, loaded.getLevel());
        assertEquals("新上衣", loaded.getName());
        assertEquals(0, loaded.getSort());
        assertEquals(CommonStatus.DISABLED, loaded.getStatus());
        assertEquals(child.getCreatedAt(), loaded.getCreatedAt());
        assertEquals(child.getVersion(), loaded.getVersion());
        assertEquals(0, jdbcTemplate.queryForObject("SELECT status FROM category WHERE id = ?",
                Integer.class, child.getId()));
        assertEquals(root, loadedCategory(root.getId()));
    }

    /** 无实际变化时，连 updated_at 也不应刷新。 */
    @Test
    void updateWithSameValuesPreservesStoredTimestamp() {
        // Arrange：固定旧时间，不依赖 sleep 等待时钟变化。
        Category saved = categoryRepository.save(CategoryDomainService.create("服装", null, 5));
        jdbcTemplate.update("UPDATE category SET updated_at = ? WHERE id = ?", 2000L, saved.getId());
        Category before = loadedCategory(saved.getId());

        // Act：Consumer 执行了，但最终业务值与原记录相同。
        categoryRepository.update(saved.getId(), category ->
                CategoryDomainService.updateBasicInfo(category, " 服装 ", 5, CommonStatus.ENABLED));

        // Assert：真实数据完整保持原状；是否未调用 Mapper 另由 Mockito 测试验证。
        assertEquals(before, loadedCategory(saved.getId()));
    }

    /** 目标不存在时，不执行 Consumer，也不新建记录冒充更新成功。 */
    @Test
    void updateRejectsMissingCategory() {
        // Arrange：使用确定未保存的正整数编号，不依赖自增序列是否从 1 开始。
        long missingId = Long.MAX_VALUE;
        AtomicBoolean called = new AtomicBoolean();

        // Act：真实查询返回空结果。
        BizException exception = assertThrows(BizException.class,
                () -> categoryRepository.update(missingId, category -> called.set(true)));

        // Assert：业务码精确、Consumer 未执行、数据库也没有新增该编号。
        assertEquals(ErrorCode.CATEGORY_NOT_FOUND.getCode(), exception.getCode());
        assertFalse(called.get());
        assertTrue(categoryRepository.findById(missingId).isEmpty());
    }

    /** Consumer 在内存修改中途失败时，不向数据库写入任何部分结果。 */
    @Test
    void updateDoesNotPersistPartialChangesWhenConsumerThrows() {
        // Arrange：保留原记录的所有字段。
        Category saved = categoryRepository.save(CategoryDomainService.create("服装", null, 5));
        Category before = loadedCategory(saved.getId());
        BizException failure = new BizException(ErrorCode.PARAM_ERROR);

        // Act：在独立副本改过两个字段后主动失败。
        BizException actual = assertThrows(BizException.class,
                () -> categoryRepository.update(saved.getId(), category -> {
                    category.setName("不应写入");
                    category.setSort(99);
                    throw failure;
                }));

        // Assert：这证明写前拦截有效，不把测试类 @Transactional 的回滚当成业务事务证据。
        assertSame(failure, actual);
        assertEquals(before, loadedCategory(saved.getId()));
    }

    /** 更新也必须受数据库同级名称唯一索引约束，不能因跳过业务查重而写入重复值。 */
    @Test
    void databaseRejectsDuplicateSiblingNameOnUpdate() {
        // Arrange：同级的两条记录原本名称不同。
        Category clothing = categoryRepository.save(CategoryDomainService.create("服装", null, 0));
        Category digital = categoryRepository.save(CategoryDomainService.create("数码", null, 5));
        Category before = loadedCategory(digital.getId());

        // Act：直接调用仓储，验证数据库兜底；对 HTTP 409 的翻译留给应用层验收。
        assertThrows(DuplicateKeyException.class, () ->
                categoryRepository.update(digital.getId(), category -> category.setName("服装")));

        // Assert：失败的 SQL 没有改变记录；这是 H2 中的实际结果，不外推其他数据库行为。
        assertEquals(before, loadedCategory(digital.getId()));
        assertEquals("服装", loadedCategory(clothing.getId()).getName());
    }

    /** 内部 Consumer 误清空字段时，明确失败，不能出现其他字段已写而空值被静默忽略。 */
    @Test
    void updateRejectsClearingFieldWithoutPersistingOtherChanges() {
        // Arrange：真实记录的排序原本为 5。
        Category saved = categoryRepository.save(CategoryDomainService.create("服装", null, 5));
        Category before = loadedCategory(saved.getId());

        // Act：名称有变化，但同一次 Consumer 错误地清空了 sort。
        BizException exception = assertThrows(BizException.class,
                () -> categoryRepository.update(saved.getId(), category -> {
                    category.setName("不应写入");
                    category.setSort(null);
                }));

        // Assert：全部 diff 校验后才写库，数据库没有留下名称等部分变化。
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), exception.getCode());
        assertEquals(before, loadedCategory(saved.getId()));
    }

    /** 从真实数据库加载，目标意外缺失时给出清晰的测试失败原因。 */
    private Category loadedCategory(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new AssertionError("未查询到预期类目：" + id));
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
