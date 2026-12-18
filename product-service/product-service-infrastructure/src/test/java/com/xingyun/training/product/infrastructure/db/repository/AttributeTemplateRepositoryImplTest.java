package com.xingyun.training.product.infrastructure.db.repository;

import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import com.xingyun.training.product.infrastructure.db.entity.AttributeTemplatePO;
import com.xingyun.training.product.infrastructure.db.mapper.AttributeTemplateMapper;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * <p> @description 单元测试：AttributeTemplateRepositoryImplTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 李松岩
 * @date : 2026-12-17
 **/
class AttributeTemplateRepositoryImplTest {

    private static final long TEMPLATE_ID = 20L;
    private static final long CATEGORY_ID = 3L;
    private static final int INITIAL_VERSION = 0;

    private final AttributeTemplateMapper mapper = mock(AttributeTemplateMapper.class);
    private final AttributeTemplateRepositoryImpl repository = new AttributeTemplateRepositoryImpl(mapper);

    private AttributeTemplatePO existingTemplatePO() {
        AttributeTemplatePO po = new AttributeTemplatePO();
        po.setId(TEMPLATE_ID);
        po.setCategoryId(CATEGORY_ID);
        po.setName("颜色");
        po.setOptions("[\"白色\",\"黑色\"]");
        po.setSkuDimension(1);
        po.setRequiredFlag(1);
        po.setCreatedAt(1700000000000L);
        po.setUpdatedAt(1700000000000L);
        po.setVersion(INITIAL_VERSION);
        return po;
    }

    @Test
    void shouldFindTemplateById() {
        // Arrange
        when(mapper.selectById(TEMPLATE_ID)).thenReturn(existingTemplatePO());

        // Act
        Optional<AttributeTemplate> result = repository.findById(TEMPLATE_ID);

        // Assert
        assertTrue(result.isPresent());
        assertEquals("颜色", result.get().getName());
        assertEquals(List.of("白色", "黑色"), result.get().getOptions());
        assertTrue(result.get().getSkuDimension());
        assertTrue(result.get().getRequired());
    }

    @Test
    void shouldFindAllAndListByCategoryId() {
        // Arrange
        when(mapper.selectList(any())).thenReturn(List.of(existingTemplatePO()));

        // Act
        List<AttributeTemplate> all = repository.findAll();
        List<AttributeTemplate> byCategory = repository.listByCategoryId(CATEGORY_ID);
        List<AttributeTemplate> nullCategory = repository.listByCategoryId(null);

        // Assert
        assertEquals(1, all.size());
        assertEquals(1, byCategory.size());
        assertTrue(nullCategory.isEmpty());
    }

    @Test
    void shouldCheckExistsByCategoryIdAndName() {
        // Arrange
        when(mapper.selectCount(any())).thenReturn(1L, 0L);

        // Act
        boolean exists = repository.existsByCategoryIdAndName(CATEGORY_ID, "颜色");
        boolean notExists = repository.existsByCategoryIdAndName(CATEGORY_ID, "尺码");

        // Assert
        assertTrue(exists);
        assertFalse(notExists);
    }

    @Test
    void shouldSaveTemplateAndBackfillId() {
        // Arrange
        AttributeTemplate template = new AttributeTemplate();
        template.setCategoryId(CATEGORY_ID);
        template.setName("颜色");
        template.setOptions(List.of("白色", "黑色"));
        template.setSkuDimension(Boolean.TRUE);
        template.setRequired(Boolean.TRUE);

        doAnswer(invocation -> {
            AttributeTemplatePO po = invocation.getArgument(0);
            po.setId(TEMPLATE_ID);
            return 1;
        }).when(mapper).insert(any(AttributeTemplatePO.class));

        // Act
        AttributeTemplate saved = repository.save(template);

        // Assert
        assertEquals(TEMPLATE_ID, saved.getId());
        assertNotNull(saved.getCreatedAt());
        assertNotNull(saved.getUpdatedAt());
        assertEquals(INITIAL_VERSION, saved.getVersion());
        verify(mapper).insert(any(AttributeTemplatePO.class));
    }

    @Test
    void shouldThrowConflictWhenSaveHitsDuplicateKey() {
        // Arrange
        AttributeTemplate template = new AttributeTemplate();
        template.setCategoryId(CATEGORY_ID);
        template.setName("颜色");
        when(mapper.insert(any(AttributeTemplatePO.class)))
                .thenThrow(new DuplicateKeyException("uk_attribute_category_name"));

        // Act
        BizException ex = assertThrows(BizException.class, () -> repository.save(template));

        // Assert
        assertEquals(ProductServiceErrorCode.CONFLICT.getCode(), ex.getCode());
    }

    @Test
    void shouldRejectSaveWhenIdAlreadyPresent() {
        // Arrange
        AttributeTemplate template = new AttributeTemplate();
        template.setId(TEMPLATE_ID);

        // Act
        BizException ex = assertThrows(BizException.class, () -> repository.save(template));

        // Assert
        assertEquals(ProductServiceErrorCode.PARAM_ERROR.getCode(), ex.getCode());
        verifyNoInteractions(mapper);
    }
}
