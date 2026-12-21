package com.xingyun.training.product.infrastructure.db.repository;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import com.xingyun.training.product.domain.model.BaseEntity;
import com.xingyun.training.product.infrastructure.db.entity.AttributeTemplatePO;
import com.xingyun.training.product.infrastructure.db.mapper.AttributeTemplateMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Mock 仅用于观察写库边界；查询条件、排序和唯一索引另用真实 H2 测试。 */
@ExtendWith(MockitoExtension.class)
class AttributeTemplateRepositoryTest {
    @Mock
    private AttributeTemplateMapper mapper;
    private AttributeTemplateRepositoryImpl repository;

    /** 连接真实仓储和真实转换器，不通过 Spring 注入。 */
    @BeforeEach
    void setUp() {
        repository = new AttributeTemplateRepositoryImpl(mapper);
    }

    /** save 只接受未保存对象；非法调用必须在任何 Mapper 操作前拒绝。 */
    @Test
    void rejectsNullAndExistingIdWithoutAccessingMapper() {
        BizException nullError = assertThrows(BizException.class, () -> repository.save(null));
        AttributeTemplate existing = template();
        existing.setId(20L);
        BizException idError = assertThrows(BizException.class, () -> repository.save(existing));
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), nullError.getCode());
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), idError.getCode());
        verifyNoInteractions(mapper);
    }

    /** 元数据由仓储决定，并且必须在 insert 成功返回后才回填原聚合。 */
    @Test
    void fillsMetadataOnlyAfterInsert() {
        AttributeTemplate template = template();
        when(mapper.insert(any(AttributeTemplatePO.class))).thenAnswer(invocation -> {
            AttributeTemplatePO po = invocation.getArgument(0);
            assertNull(template.getId());
            assertEquals(100L, template.getCreatedAt());
            assertEquals(200L, template.getUpdatedAt());
            assertEquals(9, template.getVersion());
            assertEquals(po.getCreatedAt(), po.getUpdatedAt());
            assertNotEquals(100L, po.getCreatedAt());
            assertEquals(BaseEntity.INITIAL_VERSION, po.getVersion());
            assertEquals("[\"红\"]", po.getOptions());
            po.setId(30L);
            return 1;
        });

        long before = System.currentTimeMillis();
        assertSame(template, repository.save(template));
        assertEquals(30L, template.getId());
        assertEquals(template.getCreatedAt(), template.getUpdatedAt());
        assertTrue(template.getCreatedAt() >= before);
        assertTrue(template.getCreatedAt() <= System.currentTimeMillis());
        assertEquals(BaseEntity.INITIAL_VERSION, template.getVersion());
        verify(mapper).insert(any(AttributeTemplatePO.class));
        verifyNoMoreInteractions(mapper);
    }

    /** 即使驱动在抛错前改过 PO，也不能把失败写入的元数据回填原对象。 */
    @Test
    void leavesOriginalObjectUnchangedWhenInsertFails() {
        AttributeTemplate template = template();
        DuplicateKeyException failure = new DuplicateKeyException("重复名称");
        when(mapper.insert(any(AttributeTemplatePO.class))).thenAnswer(invocation -> {
            AttributeTemplatePO po = invocation.getArgument(0);
            po.setId(30L);
            throw failure;
        });

        assertSame(failure, assertThrows(DuplicateKeyException.class, () -> repository.save(template)));
        assertNull(template.getId());
        assertEquals(100L, template.getCreatedAt());
        assertEquals(200L, template.getUpdatedAt());
        assertEquals(9, template.getVersion());
        assertEquals(List.of("红"), template.getOptions());
    }

    /** 刻意设置旧元数据，用于证明仓储重新赋值但失败时不污染输入。 */
    private AttributeTemplate template() {
        AttributeTemplate template = new AttributeTemplate();
        template.setCategoryId(10L);
        template.setName("颜色");
        template.setOptions(List.of("红"));
        template.setSkuDimension(true);
        template.setRequired(false);
        template.setCreatedAt(100L);
        template.setUpdatedAt(200L);
        template.setVersion(9);
        return template;
    }
}
