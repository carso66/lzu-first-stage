package com.xingyun.training.product.application.facade.domain.impl;

import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.attribute.repository.AttributeTemplateRepository;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * <p> @description 属性模板领域门面单元测试。
 *
 * @author : 李松岩
 * @date : 2026-12-17
 **/
@ExtendWith(MockitoExtension.class)
class AttributeTemplateDomainFacadeImplTest {

    @Mock
    private AttributeTemplateRepository attributeTemplateRepository;

    private AttributeTemplateDomainFacadeImpl facade;

    @BeforeEach
    void setUp() {
        facade = new AttributeTemplateDomainFacadeImpl(attributeTemplateRepository);
    }

    @Test
    void createsTemplateWithDefaults() {
        // Arrange
        AttributeTemplate input = new AttributeTemplate();
        input.setCategoryId(3L);
        input.setName("面料");
        when(attributeTemplateRepository.existsByCategoryIdAndName(3L, "面料")).thenReturn(false);
        when(attributeTemplateRepository.save(any(AttributeTemplate.class))).thenAnswer(inv -> {
            AttributeTemplate arg = inv.getArgument(0);
            arg.setId(10L);
            return arg;
        });

        // Act
        AttributeTemplate saved = facade.create(input);

        // Assert
        assertEquals(10L, saved.getId());
        assertFalse(saved.getSkuDimension());
        assertFalse(saved.getRequired());
        verify(attributeTemplateRepository).save(input);
    }

    @Test
    void rejectsDuplicateAttributeNameWithConflict() {
        // Arrange
        AttributeTemplate input = new AttributeTemplate();
        input.setCategoryId(3L);
        input.setName("颜色");
        when(attributeTemplateRepository.existsByCategoryIdAndName(3L, "颜色")).thenReturn(true);

        // Act
        BizException exception = assertThrows(BizException.class, () -> facade.create(input));

        // Assert
        assertEquals(ProductServiceErrorCode.CONFLICT, exception.getErrorCode());
        verify(attributeTemplateRepository, never()).save(any());
    }

    @Test
    void listsByCategoryIdOrAll() {
        // Arrange
        AttributeTemplate t1 = new AttributeTemplate();
        t1.setId(1L);
        AttributeTemplate t2 = new AttributeTemplate();
        t2.setId(2L);
        when(attributeTemplateRepository.listByCategoryId(3L)).thenReturn(List.of(t1));
        when(attributeTemplateRepository.findAll()).thenReturn(List.of(t1, t2));

        // Act
        List<AttributeTemplate> byCat = facade.list(3L);
        List<AttributeTemplate> all = facade.list(null);

        // Assert
        assertEquals(1, byCat.size());
        assertEquals(2, all.size());
        verify(attributeTemplateRepository).listByCategoryId(3L);
        verify(attributeTemplateRepository).findAll();
    }
}
