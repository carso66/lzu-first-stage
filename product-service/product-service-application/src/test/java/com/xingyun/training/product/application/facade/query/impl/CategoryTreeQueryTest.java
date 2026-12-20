package com.xingyun.training.product.application.facade.query.impl;

import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.application.facade.domain.impl.CategoryDomainFacadeImpl;
import com.xingyun.training.product.client.response.CategoryResponse;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.domain.aggregate.category.repository.CategoryRepository;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

/**
 * 验证类目树查询与内存组装，不启用 Spring 和数据库
 *
 * @author 令小刚
 */
@ExtendWith(MockitoExtension.class)
class CategoryTreeQueryTest {

    /** 模拟仓储，控制返回结点及其顺序 */
    @Mock
    private CategoryRepository categoryRepository;

    /** 被测查询组件 */
    private CategoryQueryFacadeImpl queryFacade;

    /** 连接真实查询组件与领域门面 */
    @BeforeEach
    void setUp() {
        CategoryDomainFacadeImpl domainFacade =
                new CategoryDomainFacadeImpl(categoryRepository);
        queryFacade = new CategoryQueryFacadeImpl(domainFacade);
    }

    /** 没有数据时应该返回空列表 */
    @Test
    void returnsEmptyTreeWhenNoCategories() {
        // Arrange: 仓储没有查到类目
        when(categoryRepository.findAll()).thenReturn(List.of());

        // Act: 执行树查询
        List<CategoryResponse> tree = queryFacade.tree();

        // Assert: 返回非 null 的空集合，且只查询一次
        assertNotNull(tree);
        assertTrue(tree.isEmpty());
        verify(categoryRepository, times(1)).findAll();
        verifyNoMoreInteractions(categoryRepository);
    }

    /** 数据顺序打乱时，仍然正确组装三级树并进行同级排序 */
    @Test
    void buildSortedTreeFromUnorderCategories() {
        // Arrange: 构造两个根节点和三级父子关系
        Category clothing = node(10L, 0L, "服装", 1, 5);
        Category tops = node(20L, 10L, "上衣", 2, 8);
        Category tshirt = node(30L, 20L, "T恤", 3, 0);
        Category digital = node(40L, 0L, "数码", 1, 1);
        Category trousers = node(50L, 10L, "裤装", 2, 2);

        // 准备禁用结点，验证查询不会擅自过滤禁用类目
        trousers.setStatus(CommonStatus.DISABLED);

        // 子节点刻意排在了父节点前面，避免测试依赖输入顺序
        when(categoryRepository.findAll()).thenReturn(
                List.of(tshirt, tops, clothing, trousers, digital)
        );

        // Act: 查询并组装
        List<CategoryResponse> tree = queryFacade.tree();

        // Assert: 顶级按 sort 排序，数码在服装前面
        assertEquals(
                List.of(40L, 10L),
                tree.stream().map(CategoryResponse::getId).toList()
        );

        // Assert
        CategoryResponse clothingNode = tree.get(1);
        assertEquals(
                List.of(50L, 20L),
                clothingNode.getChildren().stream()
                        .map(CategoryResponse::getId)
                        .toList()
        );

        // Assert：禁用结点仍保留，状态正确转换为整数
        assertEquals(0, clothingNode.getChildren().get(0).getStatus());

        // Assert: 上衣下面挂有 T恤，叶子结点的 children 为空
        CategoryResponse topsNode = clothingNode.getChildren().get(1);
        assertEquals(1, topsNode.getChildren().size());
        CategoryResponse tshirtNode = topsNode.getChildren().get(0);
        assertEquals(30L, tshirtNode.getId());
        assertEquals(20L, tshirtNode.getParentId());
        assertEquals(3, tshirtNode.getLevel());
        assertTrue(tshirtNode.getChildren().isEmpty());

        // Assert: 整个查询只访问一次仓储，没有逐结点查库
        verify(categoryRepository, times(1)).findAll();
        verifyNoMoreInteractions(categoryRepository);
    }

    /** 构造测试结点，编号显式指定，不涉及数据库生成 */
    private Category node (
            Long id, Long parentId, String name, int level, int sort
    ) {
        Category category = new Category();
        category.setId(id);
        category.setParentId(parentId);
        category.setName(name);
        category.setLevel(level);
        category.setSort(sort);
        category.setStatus(CommonStatus.ENABLED);
        return category;
    }
}