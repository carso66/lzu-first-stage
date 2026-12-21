package com.xingyun.training.product.server.repository;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.domain.model.category.Category;
import com.xingyun.training.product.domain.repository.CategoryRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** 类目仓储集成测试，验证同级查重、排序和局部更新。 */
@SpringBootTest
@Transactional
class CategoryRepositoryImplTest {

    @Autowired
    private CategoryRepository repository;

    @Autowired
    private JdbcTemplate jdbc;

    private Category newCategory(Long parentId, String name, int sort) {
        Category category = new Category();
        category.setParentId(parentId);
        category.setName(name);
        category.setLevel(parentId == 0L ? 1 : 2);
        category.setSort(sort);
        category.setStatus(CommonStatus.ENABLED);
        return category;
    }

    @Test
    void shouldSaveAndReadBack() {
        Category category = newCategory(0L, "服装", 1);

        Category saved = repository.save(category);

        assertNotNull(category.getId());
        assertEquals(category.getId(), saved.getId());
        assertNotNull(saved.getCreatedAt());
        assertEquals(saved.getCreatedAt(), saved.getUpdatedAt());
        assertEquals(0, saved.getVersion());
        assertEquals(category, repository.findById(category.getId()).orElseThrow());
    }

    @Test
    void shouldRejectNullAndExistingIdOnInsert() {
        Category category = newCategory(0L, "服装", 1);
        category.setId(10L);

        BizException missing = assertThrows(BizException.class, () -> repository.save(null));
        BizException withId = assertThrows(BizException.class, () -> repository.save(category));

        assertEquals(ErrorCode.PARAM_ERROR.getCode(), missing.getCode());
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), withId.getCode());
    }

    @Test
    void shouldOrderBySortThenId() {
        Category last = repository.save(newCategory(0L, "服装", 5));
        Category first = repository.save(newCategory(0L, "家居", 1));
        Category second = repository.save(newCategory(0L, "数码", 1));

        assertEquals(List.of(first, second, last), repository.findAll());
    }

    @Test
    void shouldCheckSiblingNamesAndExcludeCurrentCategory() {
        Category root = repository.save(newCategory(0L, "服装", 1));
        Category child = repository.save(newCategory(root.getId(), "上衣", 1));

        assertTrue(repository.existsSiblingName(null, "服装", null));
        assertTrue(repository.existsSiblingName(0L, "服装", null));
        assertFalse(repository.existsSiblingName(0L, "上衣", null));
        assertTrue(repository.existsSiblingName(root.getId(), "上衣", null));
        assertFalse(repository.existsSiblingName(root.getId(), "上衣", child.getId()));
        assertTrue(repository.existsSiblingName(root.getId(), "上衣", root.getId()));
    }

    @Test
    void shouldUpdateParentLevelSortAndStatusTogether() {
        Category root = repository.save(newCategory(0L, "服装", 1));
        Category child = repository.save(newCategory(0L, "上衣", 2));

        repository.update(child.getId(), category -> {
            category.setParentId(root.getId());
            category.setLevel(2);
            category.setSort(3);
            category.setStatus(CommonStatus.DISABLED);
        });

        Category actual = repository.findById(child.getId()).orElseThrow();
        assertEquals(root.getId(), actual.getParentId());
        assertEquals(2, actual.getLevel());
        assertEquals(3, actual.getSort());
        assertEquals(CommonStatus.DISABLED, actual.getStatus());
        assertEquals("上衣", actual.getName());
        assertEquals(child.getCreatedAt(), actual.getCreatedAt());
    }

    @Test
    void shouldNotOverwriteAnUnrelatedChangeWhenRenaming() {
        Category saved = repository.save(newCategory(0L, "服装", 1));

        repository.update(saved.getId(), category -> {
            // 在仓储读完原值后单独改排序。整对象写回会把 9 错误地覆盖为 1。
            jdbc.update("UPDATE category SET sort = ? WHERE id = ?", 9, saved.getId());
            category.setName("服饰");
        });

        Category actual = repository.findById(saved.getId()).orElseThrow();
        assertEquals("服饰", actual.getName());
        assertEquals(9, actual.getSort());
    }

    @Test
    void shouldSkipUpdateWhenNothingChanges() {
        Category saved = repository.save(newCategory(0L, "服装", 1));
        // 固定旧时间，避免两次操作恰好在同一毫秒内完成而误判。
        jdbc.update("UPDATE category SET updated_at = ? WHERE id = ?", 1000L, saved.getId());

        repository.update(saved.getId(), category -> category.setName("服装"));

        assertEquals(1000L, repository.findById(saved.getId()).orElseThrow().getUpdatedAt());
    }

    @Test
    void shouldDistinguishMissingReadFromMissingUpdate() {
        assertTrue(repository.findById(-1L).isEmpty());

        BizException error = assertThrows(BizException.class,
                () -> repository.update(-1L, category -> category.setName("上衣")));

        assertEquals(ErrorCode.CATEGORY_NOT_FOUND.getCode(), error.getCode());
    }
}
