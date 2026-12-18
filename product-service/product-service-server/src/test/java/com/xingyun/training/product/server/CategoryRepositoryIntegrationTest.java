package com.xingyun.training.product.server;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.domain.model.BaseEntity;
import com.xingyun.training.product.domain.model.category.Category;
import com.xingyun.training.product.domain.repository.CategoryRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 用独立的 H2 库验证类目仓储。每个测试结束后回滚测试数据。
 *
 * @author 唐荣君
 * @date 2026-12-18
 */
@SpringBootTest(properties =
        "spring.datasource.url=jdbc:h2:mem:category_repository_test;MODE=MySQL;DATABASE_TO_LOWER=TRUE")
@Transactional
class CategoryRepositoryIntegrationTest {

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void saveFillsGeneratedIdAndFindByIdReadsItBack() {
        // Arrange
        Category category = newCategory(0L, "服装", 2);

        // Act
        Category saved = categoryRepository.save(category);
        Category stored = categoryRepository.findById(saved.getId()).orElseThrow();

        // Assert
        assertSame(category, saved);
        assertNotNull(saved.getId());
        assertNotNull(stored.getCreatedAt());
        assertEquals(stored.getCreatedAt(), stored.getUpdatedAt());
        assertEquals(BaseEntity.INITIAL_VERSION, stored.getVersion());
        assertEquals(saved, stored);
        assertTrue(categoryRepository.findById(Long.MAX_VALUE).isEmpty());
    }

    @Test
    void findAllOrdersBySortThenIdAndKeepsDisabledRows() {
        // Arrange
        assertTrue(categoryRepository.findAll().isEmpty());
        Category last = categoryRepository.save(newCategory(0L, "配件", 5));
        Category first = categoryRepository.save(newCategory(0L, "服装", 1));
        Category disabled = newCategory(first.getId(), "上衣", 1);
        disabled.setStatus(CommonStatus.DISABLED);
        categoryRepository.save(disabled);

        // Act
        var rows = categoryRepository.findAll();

        // Assert
        assertEquals(3, rows.size());
        assertEquals(first.getId(), rows.get(0).getId());
        assertEquals(disabled.getId(), rows.get(1).getId());
        assertEquals(CommonStatus.DISABLED, rows.get(1).getStatus());
        assertEquals(last.getId(), rows.get(2).getId());
    }

    @Test
    void updateWritesOnlyChangedColumnsAndRefreshesUpdatedAt() {
        // Arrange
        Category category = categoryRepository.save(newCategory(0L, "服装", 1));
        Long id = category.getId();
        jdbcTemplate.update("UPDATE category SET updated_at = ? WHERE id = ?", 10L, id);

        // Act
        categoryRepository.update(id, edited -> {
            // 模拟读出类目后，另一处更新了名称。当前操作只需要修改排序。
            jdbcTemplate.update("UPDATE category SET name = ? WHERE id = ?", "服饰", id);
            edited.setSort(9);
        });
        Category stored = categoryRepository.findById(id).orElseThrow();

        // Assert
        assertEquals("服饰", stored.getName());
        assertEquals(9, stored.getSort());
        assertEquals(category.getParentId(), stored.getParentId());
        assertEquals(category.getStatus(), stored.getStatus());
        assertEquals(category.getCreatedAt(), stored.getCreatedAt());
        assertTrue(stored.getUpdatedAt() > 10L);
    }

    @Test
    void updateWithSameValuesLeavesUpdatedAtAsItWas() {
        // Arrange
        Category category = categoryRepository.save(newCategory(0L, "服装", 1));
        Long id = category.getId();
        jdbcTemplate.update("UPDATE category SET updated_at = ? WHERE id = ?", 10L, id);

        // Act
        categoryRepository.update(id, edited -> edited.setSort(1));
        Category stored = categoryRepository.findById(id).orElseThrow();

        // Assert
        assertEquals(1, stored.getSort());
        assertEquals(10L, stored.getUpdatedAt());
    }

    @Test
    void updateReportsMissingCategory() {
        // Arrange
        long missingId = Long.MAX_VALUE;

        // Act
        BizException error = assertThrows(BizException.class,
                () -> categoryRepository.update(missingId, edited -> edited.setSort(1)));

        // Assert
        assertEquals(ErrorCode.CATEGORY_NOT_FOUND.getCode(), error.getCode());
    }

    @Test
    void updateRejectsClearingAnExistingStatus() {
        // Arrange
        Category category = categoryRepository.save(newCategory(0L, "服装", 1));
        Long id = category.getId();

        // Act
        BizException error = assertThrows(BizException.class,
                () -> categoryRepository.update(id, edited -> edited.setStatus(null)));

        // Assert
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), error.getCode());
        assertEquals(CommonStatus.ENABLED, categoryRepository.findById(id).orElseThrow().getStatus());
    }

    @Test
    void siblingNameCheckRespectsParentAndCanExcludeCurrentCategory() {
        // Arrange
        Category clothing = categoryRepository.save(newCategory(0L, "服装", 1));
        Category household = categoryRepository.save(newCategory(0L, "家居", 2));
        Category accessory = categoryRepository.save(newCategory(clothing.getId(), "配件", 1));

        // Act
        boolean nameTaken = categoryRepository.existsSiblingName(clothing.getId(), "配件", null);
        boolean nameTakenExceptSelf =
                categoryRepository.existsSiblingName(clothing.getId(), "配件", accessory.getId());
        boolean nameTakenUnderAnotherParent =
                categoryRepository.existsSiblingName(household.getId(), "配件", null);

        // Assert
        assertTrue(nameTaken);
        assertFalse(nameTakenExceptSelf);
        assertFalse(nameTakenUnderAnotherParent);
    }

    @Test
    void databaseRejectsDuplicateNameUnderSameParent() {
        // Arrange
        categoryRepository.save(newCategory(0L, "服装", 1));
        Category duplicate = newCategory(0L, "服装", 9);

        // Act
        DuplicateKeyException error = assertThrows(DuplicateKeyException.class,
                () -> categoryRepository.save(duplicate));

        // Assert
        String causeMessage = error.getMostSpecificCause().getMessage().toLowerCase(Locale.ROOT);
        assertTrue(causeMessage.contains("uk_category_parent_name"));
    }

    /** 准备要新增的类目，根类目的 parentId 为 0。 */
    private Category newCategory(Long parentId, String name, int sort) {
        Category category = new Category();
        category.setParentId(parentId);
        category.setName(name);
        category.setSort(sort);
        category.setLevel(parentId == 0L ? 1 : 2);
        category.setStatus(CommonStatus.ENABLED);
        return category;
    }
}
