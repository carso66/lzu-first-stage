package com.xingyun.training.product.domain.service;

import com.xingyun.training.product.domain.model.category.Category;

import java.util.List;

/** 类目领域规则，具体校验在第 9 步实现。 */
public final class CategoryDomainService {

    private CategoryDomainService() {
    }

    /** 校验类目已启用。 */
    public static void assertEnabled(Category category) {
        throw new UnsupportedOperationException("TODO: 校验类目状态");
    }

    /** 同级名称重复时拒绝创建或修改。 */
    public static void assertNameUnique(boolean exists) {
        throw new UnsupportedOperationException("TODO: 校验同级类目重名");
    }

    /** 沿新父类目的父链检查，禁止将类目移到自身或子孙节点下。 */
    public static void assertNoCycle(Long categoryId, Long newParentId, List<Category> categories) {
        throw new UnsupportedOperationException("TODO: 类目防环");
    }

    /** 顶级类目的 parent 为 null，层级为 1，子类目的层级为父级加 1。 */
    public static int calculateLevel(Category parent) {
        throw new UnsupportedOperationException("TODO: 计算类目层级");
    }
}
