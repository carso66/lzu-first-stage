package com.xingyun.training.product.infrastructure.db.repository;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.infrastructure.db.entity.CategoryPO;
import com.xingyun.training.product.infrastructure.db.mapper.CategoryMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** 捕获 Mapper 写入参数，验证只写差异字段，不启动 Spring，也不 Mock 转换器。 */
@ExtendWith(MockitoExtension.class)
class CategoryRepositoryUpdateTest {

    /** 仅模拟数据库端口，转换和仓储逻辑使用真实实现。 */
    @Mock
    private CategoryMapper categoryMapper;

    private CategoryRepositoryImpl repository;

    /** 每个测试使用独立仓储与 Mockito 桩，避免分支间相互影响。 */
    @BeforeEach
    void setUp() {
        repository = new CategoryRepositoryImpl(categoryMapper);
    }

    /** 只改名称时，提交的 PO 不应携带旧父编号、旧排序或其他无关字段。 */
    @Test
    void writesOnlyChangedNameAndManagedTimestamp() {
        // Arrange：准备完整的旧数据；修改 Consumer 看不到 Mapper 返回的 PO 本身。
        CategoryPO original = existingPO();
        when(categoryMapper.selectById(20L)).thenReturn(original);
        when(categoryMapper.updateById(any(CategoryPO.class))).thenReturn(1);
        long beforeUpdate = System.currentTimeMillis();

        // Act：同时尝试改元数据，验证仓储不会将其转成可更新字段。
        repository.update(20L, category -> {
            category.setName("新上衣");
            category.setId(999L);
            category.setCreatedAt(999L);
            category.setUpdatedAt(999L);
            category.setVersion(999);
        });
        long afterUpdate = System.currentTimeMillis();

        // Assert：整体比较 patch，确保不是只检查 name 而漏掉意外携带的其他字段。
        CategoryPO patch = capturedPatch();
        CategoryPO expected = new CategoryPO();
        expected.setId(20L);
        expected.setName("新上衣");
        expected.setUpdatedAt(patch.getUpdatedAt());
        assertEquals(expected, patch);
        assertNotNull(patch.getUpdatedAt());
        assertTrue(patch.getUpdatedAt() >= beforeUpdate && patch.getUpdatedAt() <= afterUpdate);
        assertEquals(existingPO(), original);
        verifyNoMoreInteractions(categoryMapper);
    }

    /** 五种业务字段分别修改时，都只携带该字段，且 0 值不会被当作未提供。 */
    @ParameterizedTest
    @ValueSource(strings = {"parentId", "name", "level", "sort", "status"})
    void updatesEachBusinessFieldIndependently(String field) {
        // Arrange：非零旧值便于检验移到顶级、排序归零和禁用的写入。
        when(categoryMapper.selectById(20L)).thenReturn(existingPO());
        when(categoryMapper.updateById(any(CategoryPO.class))).thenReturn(1);
        CategoryPO expected = new CategoryPO();
        expected.setId(20L);

        // Act：每次测试只指定一个字段。
        repository.update(20L, category -> {
            switch (field) {
                case "parentId" -> { category.setParentId(0L); expected.setParentId(0L); }
                case "name" -> { category.setName("新上衣"); expected.setName("新上衣"); }
                case "level" -> { category.setLevel(1); expected.setLevel(1); }
                case "sort" -> { category.setSort(0); expected.setSort(0); }
                case "status" -> { category.setStatus(CommonStatus.DISABLED); expected.setStatus(0); }
                default -> throw new AssertionError("未覆盖的字段：" + field);
            }
        });

        // Assert：SQL 参数只包含该次差异；不在此测试中模拟整棵树业务校验。
        CategoryPO patch = capturedPatch();
        expected.setUpdatedAt(patch.getUpdatedAt());
        assertEquals(expected, patch);
        verifyNoMoreInteractions(categoryMapper);
    }

    /** 把业务字段设成原值，或仅修改仓储管理的元数据，都不应产生 UPDATE。 */
    @Test
    void skipsUpdateWhenBusinessFieldsAreUnchanged() {
        // Arrange：模拟已有记录。
        when(categoryMapper.selectById(20L)).thenReturn(existingPO());

        // Act：业务字段实际无变化，元数据也不是本接口允许写入的字段。
        repository.update(20L, category -> {
            category.setName("上衣");
            category.setSort(5);
            category.setId(999L);
            category.setCreatedAt(999L);
            category.setUpdatedAt(999L);
            category.setVersion(999);
        });

        // Assert：只有一次读取；未触发任何写入，更新时间也不会被刷新。
        verify(categoryMapper).selectById(20L);
        verifyNoMoreInteractions(categoryMapper);
    }

    /** 原来就为空且此次没有修改的可空列，不应阻塞其他字段的正常更新。 */
    @Test
    void preservesExistingNullFieldsWhenUpdatingName() {
        // Arrange：兼容原表允许为空的 sort，不扩大成本轮数据修复任务。
        CategoryPO original = existingPO();
        original.setSort(null);
        when(categoryMapper.selectById(20L)).thenReturn(original);
        when(categoryMapper.updateById(any(CategoryPO.class))).thenReturn(1);

        // Act：只修改名称。
        repository.update(20L, category -> category.setName("新上衣"));

        // Assert：不会把 sort 自动补成 0，也不要求修复旧空值。
        CategoryPO patch = capturedPatch();
        assertEquals("新上衣", patch.getName());
        assertNull(patch.getSort());
        assertNull(original.getSort());
        verifyNoMoreInteractions(categoryMapper);
    }

    /** 没有目标时，不调用 Consumer，也不执行写入。 */
    @Test
    void rejectsMissingCategoryBeforeCallingConsumer() {
        // Arrange：Mapper 默认返回 null。
        AtomicBoolean called = new AtomicBoolean();

        // Act + Assert：缺失目标有精确业务码。
        assertCode(ErrorCode.CATEGORY_NOT_FOUND,
                () -> repository.update(20L, category -> called.set(true)));
        assertFalse(called.get());
        verify(categoryMapper).selectById(20L);
        verifyNoMoreInteractions(categoryMapper);
    }

    /** 错误编号和缺失 Consumer 在访问数据库前被拒绝。 */
    @Test
    void rejectsInvalidArgumentsBeforeReadingDatabase() {
        // Arrange：空操作本身合法，只有编号或 Consumer 参数非法。
        Consumer<Category> unchanged = category -> { };

        // Act + Assert：统一参数错误，无任何数据库交互。
        assertCode(ErrorCode.PARAM_ERROR, () -> repository.update(null, unchanged));
        assertCode(ErrorCode.PARAM_ERROR, () -> repository.update(0L, unchanged));
        assertCode(ErrorCode.PARAM_ERROR, () -> repository.update(-1L, unchanged));
        assertCode(ErrorCode.PARAM_ERROR, () -> repository.update(20L, null));
        verifyNoInteractions(categoryMapper);
    }

    /** Consumer 中途抛出异常时，不写回其已经改过的部分字段。 */
    @Test
    void doesNotWriteWhenConsumerThrows() {
        // Arrange：保留 Mapper 原始对象，检查它未被副本修改污染。
        CategoryPO original = existingPO();
        when(categoryMapper.selectById(20L)).thenReturn(original);
        BizException failure = new BizException(ErrorCode.CATEGORY_CYCLE);

        // Act：先在副本修改，再模拟领域校验失败。
        BizException actual = assertThrows(BizException.class,
                () -> repository.update(20L, category -> {
                    category.setName("不该保存的名称");
                    category.setParentId(0L);
                    throw failure;
                }));

        // Assert：原异常不被吞掉，且没有任何写库交互。
        assertSame(failure, actual);
        assertEquals(existingPO(), original);
        verify(categoryMapper).selectById(20L);
        verifyNoMoreInteractions(categoryMapper);
    }

    /** 拒绝内部 Consumer 清空业务字段，避免 null 被 MyBatis 静默忽略。 */
    @ParameterizedTest
    @ValueSource(strings = {"parentId", "name", "level", "sort", "status"})
    void rejectsClearingBusinessFieldsBeforeWriting(String field) {
        // Arrange：旧字段均为非空值。
        when(categoryMapper.selectById(20L)).thenReturn(existingPO());

        // Act + Assert：所有 diff 计算结束前都不会写库，即便之前已经设置了其他字段。
        assertCode(ErrorCode.PARAM_ERROR, () -> repository.update(20L, category -> {
            category.setName("不该部分保存");
            switch (field) {
                case "parentId" -> category.setParentId(null);
                case "name" -> category.setName(null);
                case "level" -> category.setLevel(null);
                case "sort" -> category.setSort(null);
                case "status" -> category.setStatus(null);
                default -> throw new AssertionError("未覆盖的字段：" + field);
            }
        }));
        verify(categoryMapper).selectById(20L);
        verifyNoMoreInteractions(categoryMapper);
    }

    /** 读取后目标被删除导致影响行数为 0 时，不报告虚假的更新成功。 */
    @Test
    void rejectsZeroAffectedRows() {
        // Arrange：Mockito 的 updateById 默认返回 0。
        when(categoryMapper.selectById(20L)).thenReturn(existingPO());

        // Act + Assert：错误表示目标已不存在，不表示已实现乐观锁。
        assertCode(ErrorCode.CATEGORY_NOT_FOUND,
                () -> repository.update(20L, category -> category.setName("新上衣")));
        verify(categoryMapper).selectById(20L);
        verify(categoryMapper).updateById(any(CategoryPO.class));
        verifyNoMoreInteractions(categoryMapper);
    }

    /** 捕获唯一一次写入，并验证唯一一次读取。 */
    private CategoryPO capturedPatch() {
        ArgumentCaptor<CategoryPO> captor = ArgumentCaptor.forClass(CategoryPO.class);
        verify(categoryMapper).selectById(20L);
        verify(categoryMapper).updateById(captor.capture());
        return captor.getValue();
    }

    /** 精确断言业务码，不把其他运行时异常误当成预期失败。 */
    private void assertCode(ErrorCode expected, Runnable action) {
        BizException exception = assertThrows(BizException.class, action::run);
        assertEquals(expected.getCode(), exception.getCode());
    }

    /** 每次返回完整且独立的数据库记录，便于比较未变字段。 */
    private CategoryPO existingPO() {
        CategoryPO po = new CategoryPO();
        po.setId(20L);
        po.setParentId(10L);
        po.setName("上衣");
        po.setLevel(2);
        po.setSort(5);
        po.setStatus(1);
        po.setCreatedAt(1000L);
        po.setUpdatedAt(2000L);
        po.setVersion(7);
        return po;
    }
}
