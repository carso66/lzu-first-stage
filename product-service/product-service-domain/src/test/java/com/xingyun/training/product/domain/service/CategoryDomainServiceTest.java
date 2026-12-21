package com.xingyun.training.product.domain.service;

import com.xingyun.training.product.common.enums.category.CommonStatus;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * <p> @description 类目领域规则单测：防成环 + 同级重名。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class CategoryDomainServiceTest {

    private Category category(long id, long parentId, CommonStatus status) {
        Category c = new Category();
        c.setId(id);
        c.setParentId(parentId);
        c.setStatus(status);
        return c;
    }

    @Test
    void checkNoCycleRejectsSelfAsParent() {
        BizException ex = assertThrows(BizException.class,
                () -> CategoryDomainService.checkNoCycle(1L, 1L, new HashMap<>()));
        assertEquals(ProductServiceErrorCode.CATEGORY_CYCLE.getCode(), ex.getCode());
    }

    @Test
    void checkNoCycleRejectsMissingParent() {
        Map<Long, Category> nodeMap = new HashMap<>();
        nodeMap.put(1L, category(1L, 0L, CommonStatus.ENABLED));
        BizException ex = assertThrows(BizException.class,
                () -> CategoryDomainService.checkNoCycle(1L, 9L, nodeMap));
        assertEquals(ProductServiceErrorCode.CATEGORY_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    void checkNoCycleRejectsDisabledParent() {
        Map<Long, Category> nodeMap = new HashMap<>();
        nodeMap.put(1L, category(1L, 0L, CommonStatus.ENABLED));
        nodeMap.put(2L, category(2L, 0L, CommonStatus.DISABLED));
        BizException ex = assertThrows(BizException.class,
                () -> CategoryDomainService.checkNoCycle(1L, 2L, nodeMap));
        assertEquals(ProductServiceErrorCode.CATEGORY_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    void checkNoCycleRejectsDescendantAsParent() {
        // 1 -> 2 -> 3，把 1 的父改成 3 会成环
        Map<Long, Category> nodeMap = new HashMap<>();
        nodeMap.put(1L, category(1L, 0L, CommonStatus.ENABLED));
        nodeMap.put(2L, category(2L, 1L, CommonStatus.ENABLED));
        nodeMap.put(3L, category(3L, 2L, CommonStatus.ENABLED));
        BizException ex = assertThrows(BizException.class,
                () -> CategoryDomainService.checkNoCycle(1L, 3L, nodeMap));
        assertEquals(ProductServiceErrorCode.CATEGORY_CYCLE.getCode(), ex.getCode());
    }

    @Test
    void checkNoCycleRejectsExistingCycle() {
        // 2 -> 3 -> 2 已存在环
        Map<Long, Category> nodeMap = new HashMap<>();
        nodeMap.put(1L, category(1L, 0L, CommonStatus.ENABLED));
        nodeMap.put(2L, category(2L, 3L, CommonStatus.ENABLED));
        nodeMap.put(3L, category(3L, 2L, CommonStatus.ENABLED));
        BizException ex = assertThrows(BizException.class,
                () -> CategoryDomainService.checkNoCycle(1L, 2L, nodeMap));
        assertEquals(ProductServiceErrorCode.CATEGORY_CYCLE.getCode(), ex.getCode());
    }

    @Test
    void checkNoCycleAllowsValidMove() {
        Map<Long, Category> nodeMap = new HashMap<>();
        nodeMap.put(1L, category(1L, 0L, CommonStatus.ENABLED));
        nodeMap.put(2L, category(2L, 0L, CommonStatus.ENABLED));
        nodeMap.put(3L, category(3L, 0L, CommonStatus.ENABLED));
        assertDoesNotThrow(() -> CategoryDomainService.checkNoCycle(3L, 2L, nodeMap));
    }

    @Test
    void checkNoCycleAllowsTopLevel() {
        Map<Long, Category> nodeMap = new HashMap<>();
        nodeMap.put(1L, category(1L, 2L, CommonStatus.ENABLED));
        assertDoesNotThrow(() -> CategoryDomainService.checkNoCycle(1L, 0L, nodeMap));
    }

    @Test
    void assertSiblingNameUniqueRejectsDuplicate() {
        Category existing = new Category();
        existing.setId(1L);
        existing.setName("手机");
        BizException ex = assertThrows(BizException.class,
                () -> CategoryDomainService.assertSiblingNameUnique(List.of(existing), "手机", null));
        assertEquals(ProductServiceErrorCode.CATEGORY_NAME_EXISTS.getCode(), ex.getCode());
    }

    @Test
    void assertSiblingNameUniqueIgnoresExcludedId() {
        Category existing = new Category();
        existing.setId(1L);
        existing.setName("手机");
        assertDoesNotThrow(() -> CategoryDomainService.assertSiblingNameUnique(List.of(existing), "手机", 1L));
    }

    @Test
    void assertSiblingNameUniqueAllowsUnique() {
        Category existing = new Category();
        existing.setId(1L);
        existing.setName("手机");
        assertDoesNotThrow(() -> CategoryDomainService.assertSiblingNameUnique(List.of(existing), "电脑", null));
    }
}
