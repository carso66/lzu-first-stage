package com.xingyun.training.product.server;

import com.xingyun.training.product.application.facade.cmd.CategoryCmdFacade;
import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.client.request.CategoryCreateRequest;
import com.xingyun.training.product.client.request.CategoryUpdateRequest;
import com.xingyun.training.product.client.response.CategoryResponse;
import com.xingyun.training.product.domain.model.category.Category;
import com.xingyun.training.product.domain.repository.CategoryRepository;
import com.xingyun.training.product.infrastructure.db.repository.CategoryRepositoryImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.doThrow;

/**
 * <p> @description 类目改父级本地事务集成测试：后代更新失败时整棵子树回滚。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@SpringBootTest
class CategoryTransactionIntegrationTest {

    @Autowired
    private CategoryCmdFacade categoryCmdFacade;

    @Autowired
    private CategoryDomainFacade categoryDomainFacade;

    @Autowired
    private CategoryRepository categoryRepository;

    @SpyBean
    private CategoryRepositoryImpl repositorySpy;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void cleanTables() {
        jdbcTemplate.update("DELETE FROM sku");
        jdbcTemplate.update("DELETE FROM product");
        jdbcTemplate.update("DELETE FROM attribute_template");
        jdbcTemplate.update("DELETE FROM category");
    }

    @Test
    void movesSubtreeAndShiftsDescendantLevels() {
        Long a = create("根A", 0L);
        Long b = create("根B", 0L);
        Long c = create("子C", b);

        CategoryUpdateRequest update = new CategoryUpdateRequest();
        update.setParentId(a);
        CategoryResponse moved = categoryCmdFacade.update(b, update);

        assertEquals(a, moved.getParentId());
        assertEquals(2, moved.getLevel());
        Category child = categoryDomainFacade.getById(c);
        assertEquals(b, child.getParentId());
        assertEquals(3, child.getLevel());
    }

    @Test
    void rollsBackCurrentNodeAndAllDescendantsWhenDescendantUpdateFails() {
        Long a = create("根A", 0L);
        Long b = create("根B", 0L);
        Long c = create("子C", b);
        doThrow(new IllegalStateException("forced descendant failure"))
                .when(repositorySpy).update(any(Category.class), eq(Set.of("level")));

        CategoryUpdateRequest update = new CategoryUpdateRequest();
        update.setParentId(a);

        assertThrows(IllegalStateException.class, () -> categoryCmdFacade.update(b, update));

        Category moved = categoryRepository.findById(b).orElseThrow();
        assertEquals(0L, moved.getParentId());
        assertEquals(1, moved.getLevel());
        Category child = categoryRepository.findById(c).orElseThrow();
        assertEquals(b, child.getParentId());
        assertEquals(2, child.getLevel());
    }

    @BeforeEach
    void resetSpy() {
        doCallRealMethod().when(repositorySpy).update(any(Category.class), any());
    }

    private Long create(String name, Long parentId) {
        CategoryCreateRequest request = new CategoryCreateRequest();
        request.setName(name);
        request.setParentId(parentId);
        return categoryCmdFacade.create(request).getId();
    }
}
