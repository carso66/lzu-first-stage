package com.xingyun.training.product.server.facade;

import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.domain.model.category.Category;
import com.xingyun.training.product.domain.service.CategoryDomainService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class CategoryDomainFacadeTest {

    @Autowired
    private CategoryDomainFacade categories;

    private Category create(Category parent, String name, int sort) {
        Category category = new Category();
        category.setParentId(parent == null ? 0L : parent.getId());
        category.setLevel(CategoryDomainService.calculateLevel(parent));
        category.setName(name);
        category.setSort(sort);
        category.setStatus(CommonStatus.ENABLED);
        return categories.create(category);
    }

    @Test
    void shouldReadThreeLevelsAndSortBySortValue() {
        Category clothing = create(null, "服装", 1);
        Category tops = create(clothing, "上衣", 2);
        Category shirt = create(tops, "T恤", 3);
        Category other = create(null, "数码", 0);

        List<Category> all = categories.findAll();
        assertEquals(List.of(other, clothing, tops, shirt), all);
        assertEquals(1, categories.getById(clothing.getId()).getLevel());
        assertEquals(2, categories.getById(tops.getId()).getLevel());
        Category saved = categories.getById(shirt.getId());
        assertEquals(3, saved.getLevel());
        assertEquals(tops.getId(), saved.getParentId());
    }

    @Test
    void shouldReportMissingCategory() {
        BizException error = assertThrows(BizException.class, () -> categories.getById(Long.MAX_VALUE));
        assertEquals(ErrorCode.CATEGORY_NOT_FOUND.getCode(), error.getCode());
    }

    @Test
    void shouldCheckSiblingsAndExcludeCurrentCategoryWhenRenaming() {
        Category clothing = create(null, "服装", 1);
        Category tops = create(clothing, "上衣", 1);
        assertTrue(categories.existsSiblingName(clothing.getId(), "上衣", null));
        assertFalse(categories.existsSiblingName(clothing.getId(), "上衣", tops.getId()));
        assertFalse(categories.existsSiblingName(0L, "上衣", null));

        categories.update(tops.getId(), category -> category.setName("外套"));
        Category updated = categories.getById(tops.getId());
        assertEquals("外套", updated.getName());
        assertEquals(clothing.getId(), updated.getParentId());
        assertEquals(2, updated.getLevel());
    }

    @Test
    void shouldDetectCycleFromPersistedParentChain() {
        Category clothing = create(null, "服装", 1);
        Category tops = create(clothing, "上衣", 2);
        Category shirt = create(tops, "T恤", 3);
        List<Category> all = categories.findAll();
        BizException error = assertThrows(BizException.class,
                () -> CategoryDomainService.assertNoCycle(clothing.getId(), shirt.getId(), all));
        assertEquals(ErrorCode.CATEGORY_CYCLE.getCode(), error.getCode());
        assertEquals(0L, categories.getById(clothing.getId()).getParentId());
    }
}
