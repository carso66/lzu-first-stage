package com.xingyun.training.product.domain.service;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.domain.model.category.Category;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CategoryDomainServiceTest {

    private Category category(long id, long parentId, int level) {
        Category c = new Category();
        c.setId(id);
        c.setParentId(parentId);
        c.setLevel(level);
        c.setStatus(CommonStatus.ENABLED);
        return c;
    }

    // 服装(1) → 上衣(2) → T恤(3)
    private final Category clothing = category(1, 0, 1);
    private final Category tops = category(2, 1, 2);
    private final Category tshirt = category(3, 2, 3);
    private final List<Category> tree = List.of(clothing, tops, tshirt);

    @Test
    void shouldCalculateThreeLevels() {
        assertEquals(1, CategoryDomainService.calculateLevel(null));
        assertEquals(2, CategoryDomainService.calculateLevel(clothing));
        assertEquals(3, CategoryDomainService.calculateLevel(tops));
    }

    @Test
    void shouldAllowEnabledCategory() {
        assertDoesNotThrow(() -> CategoryDomainService.assertEnabled(clothing));
    }

    @Test
    void shouldRejectMissingCategory() {
        BizException ex = assertThrows(BizException.class,
                () -> CategoryDomainService.assertEnabled(null));
        assertEquals(ErrorCode.CATEGORY_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    void shouldRejectDisabledCategory() {
        tops.setStatus(CommonStatus.DISABLED);
        BizException ex = assertThrows(BizException.class,
                () -> CategoryDomainService.assertEnabled(tops));
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), ex.getCode());
    }

    @Test
    void shouldRejectOnlyDuplicateNames() {
        assertDoesNotThrow(() -> CategoryDomainService.assertNameUnique(false));
        BizException ex = assertThrows(BizException.class,
                () -> CategoryDomainService.assertNameUnique(true));
        assertEquals(ErrorCode.CATEGORY_NAME_EXISTS.getCode(), ex.getCode());
    }

    @Test
    void shouldAllowMovingToRootOrAnAncestor() {
        assertDoesNotThrow(() -> CategoryDomainService.assertNoCycle(3L, 0L, tree));
        assertDoesNotThrow(() -> CategoryDomainService.assertNoCycle(3L, 1L, tree));
    }

    @Test
    void shouldRejectSelfAsParent() {
        BizException ex = assertThrows(BizException.class,
                () -> CategoryDomainService.assertNoCycle(2L, 2L, tree));
        assertEquals(ErrorCode.CATEGORY_CYCLE.getCode(), ex.getCode());
    }

    @Test
    void shouldRejectMovingUnderGrandchildWithoutChangingTree() {
        BizException ex = assertThrows(BizException.class,
                () -> CategoryDomainService.assertNoCycle(1L, 3L, tree));
        assertEquals(ErrorCode.CATEGORY_CYCLE.getCode(), ex.getCode());
        assertEquals(0L, clothing.getParentId());
        assertEquals(1, clothing.getLevel());
    }

    @Test
    void shouldStopWhenParentChainAlreadyHasALoop() {
        List<Category> broken = List.of(category(4, 5, 1), category(5, 4, 2));
        BizException ex = assertThrows(BizException.class,
                () -> CategoryDomainService.assertNoCycle(1L, 4L, broken));
        assertEquals(ErrorCode.CATEGORY_CYCLE.getCode(), ex.getCode());
    }

    @Test
    void shouldRejectMissingAncestor() {
        List<Category> broken = List.of(category(3, 99, 3));
        BizException ex = assertThrows(BizException.class,
                () -> CategoryDomainService.assertNoCycle(1L, 3L, broken));
        assertEquals(ErrorCode.CATEGORY_NOT_FOUND.getCode(), ex.getCode());
    }
}
