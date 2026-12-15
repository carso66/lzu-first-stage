package com.xingyun.training.product.domain.service;

import com.xingyun.training.product.common.enums.category.CommonStatusEnum;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * <p> @description 单元测试：CategoryDomainServiceTest，覆盖同级重名、父级校验、层级计算与成环三种路径。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class CategoryDomainServiceTest {

    private static final long ROOT = 0L;
    private static final long PARENT_ID = 2L;
    private static final long CHILD_ID = 3L;

    private static Category category(long id, long parentId, int level) {
        Category category = new Category();
        category.setId(id);
        category.setParentId(parentId);
        category.setLevel(level);
        category.setStatus(CommonStatusEnum.ENABLED.getCode());
        return category;
    }

    @Test
    void checkSiblingNameShouldThrowWhenDuplicate() {
        // Arrange / Act
        BizException ex = assertThrows(BizException.class, () -> CategoryDomainService.checkSiblingName(true));

        // Assert
        assertEquals(ProductServiceErrorCode.CATEGORY_NAME_EXISTS.getCode(), ex.getCode());
    }

    @Test
    void checkSiblingNameShouldPassWhenUnique() {
        assertDoesNotThrow(() -> CategoryDomainService.checkSiblingName(false));
    }

    @Test
    void checkParentShouldThrowWhenParentMissing() {
        BizException ex = assertThrows(BizException.class, () -> CategoryDomainService.checkParent(null));

        assertEquals(ProductServiceErrorCode.CATEGORY_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    void checkParentShouldThrowWhenParentDisabled() {
        Category disabled = category(PARENT_ID, ROOT, 1);
        disabled.setStatus(CommonStatusEnum.DISABLED.getCode());

        BizException ex = assertThrows(BizException.class, () -> CategoryDomainService.checkParent(disabled));

        assertEquals(ProductServiceErrorCode.CATEGORY_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    void checkParentShouldPassWhenParentEnabled() {
        assertDoesNotThrow(() -> CategoryDomainService.checkParent(category(PARENT_ID, ROOT, 1)));
    }

    @Test
    void calculateLevelShouldReturnTopLevelWithoutParent() {
        assertEquals(1, CategoryDomainService.calculateLevel(null));
    }

    @Test
    void calculateLevelShouldReturnParentLevelPlusOne() {
        assertEquals(3, CategoryDomainService.calculateLevel(category(PARENT_ID, ROOT, 2)));
    }

    @Test
    void checkNoCycleShouldRejectSelfAsParent() {
        // Arrange：把节点挂到自己下面（自指）
        BizException ex = assertThrows(BizException.class,
                () -> CategoryDomainService.checkNoCycle(CHILD_ID, CHILD_ID, id -> null));

        assertEquals(ProductServiceErrorCode.CATEGORY_CYCLE.getCode(), ex.getCode());
    }

    @Test
    void checkNoCycleShouldRejectOwnDescendantAsParent() {
        // Arrange：1 -> 2 -> 3，把 1 挂到 3 下；追溯 3 -> 2 -> 1 时撞上自身
        Map<Long, Category> nodes = Map.of(
                PARENT_ID, category(PARENT_ID, 1L, 2),
                CHILD_ID, category(CHILD_ID, PARENT_ID, 3));

        BizException ex = assertThrows(BizException.class,
                () -> CategoryDomainService.checkNoCycle(1L, CHILD_ID, nodes::get));

        assertEquals(ProductServiceErrorCode.CATEGORY_CYCLE.getCode(), ex.getCode());
    }

    @Test
    void checkNoCycleShouldRejectExistingLoopInData() {
        // Arrange：5 的父是 6、6 的父是 5（脏数据本身已成环），必须拒绝而不是死循环
        Map<Long, Category> nodes = Map.of(
                5L, category(5L, 6L, 2),
                6L, category(6L, 5L, 2));

        BizException ex = assertThrows(BizException.class,
                () -> CategoryDomainService.checkNoCycle(9L, 5L, nodes::get));

        assertEquals(ProductServiceErrorCode.CATEGORY_CYCLE.getCode(), ex.getCode());
    }

    @Test
    void checkNoCycleShouldPassForNormalParent() {
        // Arrange：1（顶级）-> 2，把 9 挂到 2 下
        Map<Long, Category> nodes = Map.of(
                1L, category(1L, ROOT, 1),
                PARENT_ID, category(PARENT_ID, 1L, 2));

        assertDoesNotThrow(() -> CategoryDomainService.checkNoCycle(9L, PARENT_ID, nodes::get));
    }

    @Test
    void checkNoCycleShouldSkipTraceWhenMovingToTopLevel() {
        assertDoesNotThrow(() -> CategoryDomainService.checkNoCycle(CHILD_ID, ROOT, id -> {
            throw new AssertionError("升为顶级不应追溯父链");
        }));
    }
}
