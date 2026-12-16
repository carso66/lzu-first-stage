package com.xingyun.training.product.domain.model.product;

import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.domain.service.CategoryDomainService;
import org.junit.jupiter.api.Test;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.params.provider.EmptySource;

import java.util.Map;

/**
 * 类目领域服务测试。
 */
class CategoryDomainServiceTest {

    /* 辅助方法，每次调用会创建一个新的类目对象 */
    private Category existingCategory() {
        Category category = new Category();
        category.setId(20L);
        category.setParentId(10L);
        category.setLevel(2);
        category.setName("上衣");
        category.setSort(3);
        category.setStatus(CommonStatus.DISABLED);
        return category;
    }

    /* 辅助方法 */
    private Category categoryNode(Long id, Long parentId) {
        Category category = new Category();
        category.setId(id);
        category.setParentId(parentId);
        return category;
    }

    private Map<Long, Category> categoryNodes() {
        return Map.of(
            10L, categoryNode(10L, 0L),
            20L, categoryNode(20L, 10L),
            30L, categoryNode(30L, 20L),
            40L, categoryNode(40L, 0L)
        );
    }

    /* 验证顶级类目 */
    @Test
    void createRootCategoryWithDefaults() {
        // Arrange: 准备名称，包含收尾空格
        String name = " 服装 ";

        // Act: 没有父类目，未指定排序
        Category category = CategoryDomainService.create(name, null, null);

        // Assert: 检查实际结果是否符合业务逻辑
        assertEquals("服装", category.getName());
        assertEquals(0L, category.getParentId());
        assertEquals(1, category.getLevel());
        assertEquals(0, category.getSort());
        assertEquals(CommonStatus.ENABLED, category.getStatus());
    }

    /* 创建子类目验证 */
    @Test
    void createChildCategoryWithSpecifiedSort() {
        // Arrange:准备一个启用的父类目
        Category parent = new Category();
        parent.setId(20L);
        parent.setLevel(2);
        parent.setStatus(CommonStatus.ENABLED);

        // Act:调用创建方法
        Category category = CategoryDomainService.create("T恤", parent, 5);

        // Assert
        assertEquals("T恤", category.getName());
        assertEquals(20L, category.getParentId());
        assertEquals(3, category.getLevel());
        assertEquals(5, category.getSort());
        assertEquals(CommonStatus.ENABLED, category.getStatus());
    }

    /* 验证父类目已禁用，不能在它下面创建子类目 */
    @Test
    void createChildCategoryRejectDisabledParent() {
        // Arrange
        Category parent = new Category();
        parent.setId(20L);
        parent.setLevel(2);
        parent.setStatus(CommonStatus.DISABLED);  // 禁用状态

        // Act
        BizException exception = assertThrows(
                BizException.class,
                () -> CategoryDomainService.create("T恤", parent, 5)
        );

        // Assert: 检查具体拒绝原因
        assertEquals(ErrorCode.FORBIDDEN.getCode(), exception.getCode());
    }

    /* 验证非法名称会被拒绝 */
    @ParameterizedTest  // 同一个测试方法可以接收不同输入，执行多次
    @NullAndEmptySource  // 分别提供 null 和 "", 执行两次
    @ValueSource(strings = {"  "})  // 在提供 " "，执行依次
    void createRejectNullName(String name) {
        // Arrange: name 由注解提供

        // Act
        BizException exception = assertThrows(
                BizException.class,
                () -> CategoryDomainService.create(name, null, null)
        );

        // Assert
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), exception.getCode());
    }

    /* 测试正常修改，更新三个字段，保留其他字段 */
    @Test
    void updateBasicInfoChangesProvidedFields() {
        // Arrange
        Category category = existingCategory();

        // Act:修改名称、排序并重新启用
        CategoryDomainService.updateBasicInfo(
            category, " 新上衣 ", 0, CommonStatus.ENABLED
        );

        // Assert: 传入的三个字段正确更新
        assertEquals("新上衣", category.getName());
        assertEquals(0, category.getSort());
        assertEquals(CommonStatus.ENABLED, category.getStatus());


        // Assert: 不属于本次修改的字段保持原值
        assertEquals(20L, category.getId());
        assertEquals(10L, category.getParentId());
        assertEquals(2, category.getLevel());
    }

    /* 测试全传 null：表示全部保留 */
    @Test
    void updateBasicInfoKeepsFieldsWhenArgumentsAreNull() {
        // Arrange
        Category category = existingCategory();

        // Act: 没有指定任何需要的字段
        CategoryDomainService.updateBasicInfo(
                category, null, null, null
        );

        // Assert: 原来的数据保持不变
        assertEquals("上衣", category.getName());
        assertEquals(3, category.getSort());
        assertEquals(CommonStatus.DISABLED, category.getStatus());
        assertEquals(20L, category.getId());
        assertEquals(10L, category.getParentId());
        assertEquals(2, category.getLevel());
    }

    /* 测试非法名称，执行两次，并确认失败后没有发生部分修改 */
    @ParameterizedTest
    @EmptySource // 注意，不是 @NullAndEmptySource，因为修改名称为 null 是合法的“不修改”
    @ValueSource(strings = {"  "})
    void updateBasicInfoRejectsBlankName(String name) {
        // Arrange: name 分别为空字符串、纯空格
        Category category = existingCategory();

        // Act: 名称非法，但同时提交了新排序和新状态
        BizException exception = assertThrows(
                BizException.class,
                () -> CategoryDomainService.updateBasicInfo(
                        category, name, 0, CommonStatus.ENABLED)
        );

        // Assert: 整个修改被拒绝，原数据保持不变
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), exception.getCode());
        assertEquals("上衣", category.getName());
        assertEquals(3, category.getSort());
        assertEquals(CommonStatus.DISABLED, category.getStatus());
        assertEquals(20L, category.getId());
        assertEquals(10L, category.getParentId());
        assertEquals(2, category.getLevel());
    }

    /* 测试类目对象为空：明确提示类目不存在 */
    @Test
    void updateBasicInfoRejectsMissingCategory() {
        // Arrange: 目标类目对象不存在
        Category category = null;

        // Act
        BizException exception = assertThrows(
                BizException.class,
                () -> CategoryDomainService.updateBasicInfo(
                        category, "新上衣", 0, CommonStatus.ENABLED)
        );

        // Assert
        assertEquals(ErrorCode.CATEGORY_NOT_FOUND.getCode(), exception.getCode());
    }

    /* 合法移动测试 */
    @Test
    void assertNoCycleAllowsMovingToAncestor() {
        // Arrange
        Map<Long, Category> nodes = categoryNodes();

        // Act + Assert: 检查正常结束，没有抛出异常
        assertDoesNotThrow(  // 传入的操作只要抛出异常，测试就失败（与 assertThrows相反）
                () -> CategoryDomainService.assertNoCycle(30L, 10L, nodes)
        );
    }

    /* 移动到子孙下面的失败测试 */
    @Test
    void assertNoCycleRejectsMovingToDescendant() {
        // Arrange
        Map<Long, Category> nodes = categoryNodes();

        // Act: 把服装移动到孙结点 T恤下面
        BizException exception = assertThrows(
                BizException.class,
                () -> CategoryDomainService.assertNoCycle(10L, 30L, nodes)
        );

        // Assert
        assertEquals(ErrorCode.CATEGORY_CYCLE.getCode(), exception.getCode());
    }

    /* 移到顶级：允许通过 */
    @Test
    void assertNoCycleAllowsMovingToRoot() {
        // Arrange: 准备类目数据
        Map<Long, Category> nodes = categoryNodes();

        // Act + Assert：上衣移到顶级，不应抛异常
        assertDoesNotThrow(
                () -> CategoryDomainService.assertNoCycle(20L, 0L, nodes)
        );
    }

    /* 父节点选自己，拒绝 */
    @Test
    void assertNoCycleRejectsSelfAsParent() {
        // Arrange
        Map<Long, Category> nodes = categoryNodes();

        // Act: 尝试把自己设为父节点
        BizException exception = assertThrows(
                BizException.class,
                () -> CategoryDomainService.assertNoCycle(20L, 20L, nodes)
        );

        // Assert
        assertEquals(ErrorCode.CATEGORY_CYCLE.getCode(), exception.getCode());
    }

    /* 新父节点不存在：拒绝 */
    @Test
    void assertNoCycleRejectsMissingParent() {
        //Arrange
        Map<Long, Category> nodes = categoryNodes();

        // Act: 选择不存在的父类目
        BizException exception = assertThrows(
                BizException.class,
                () -> CategoryDomainService.assertNoCycle(20L, 999L, nodes)
        );

        // Assert
        assertEquals(ErrorCode.CATEGORY_NOT_FOUND.getCode(), exception.getCode());
    }

    /* 新父节点的父链已经有环：拒绝 */
    @Test
    void assertNoCycleRejectsExistingLoopInParentChain() {
        // Arrange
        Map<Long, Category> nodes = Map.of(
                10L, categoryNode(10L, 0L),
                20L, categoryNode(20L, 30L),
                30L, categoryNode(30L, 20L)
        );

        // Act: 尝试把 10 移动到这条错误父链下面
        BizException exception = assertThrows(
                BizException.class,
                () -> CategoryDomainService.assertNoCycle(10L, 20L, nodes)
        );

        // Assert
        assertEquals(ErrorCode.CATEGORY_CYCLE.getCode(), exception.getCode());
    }
}
