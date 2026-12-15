package com.xingyun.training.product.application.facade.domain.impl;

import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.attribute.repository.AttributeTemplateRepository;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * <p> @description 单元测试：AttributeTemplateDomainFacadeImplTest，覆盖名称唯一、默认值与批量查询的短路。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class AttributeTemplateDomainFacadeImplTest {

    private static final long ATTRIBUTE_ID = 7L;
    private static final String NAME = "颜色";

    private final AttributeTemplateRepository attributeTemplateRepository =
            mock(AttributeTemplateRepository.class);
    private final AttributeTemplateDomainFacadeImpl facade =
            new AttributeTemplateDomainFacadeImpl(attributeTemplateRepository);

    private static AttributeTemplate template(String name) {
        AttributeTemplate template = new AttributeTemplate();
        template.setName(name);
        return template;
    }

    @Test
    void createShouldFillDefaultsAndSave() {
        // Arrange
        when(attributeTemplateRepository.existsName(NAME, null)).thenReturn(false);
        when(attributeTemplateRepository.save(any(AttributeTemplate.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        AttributeTemplate result = facade.create(template(NAME));

        // Assert
        assertFalse(result.getSkuDimension());
        verify(attributeTemplateRepository).save(result);
    }

    @Test
    void createShouldRejectDuplicateName() {
        // Arrange
        when(attributeTemplateRepository.existsName(NAME, null)).thenReturn(true);

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.create(template(NAME)));

        // Assert
        assertEquals(ProductServiceErrorCode.ATTRIBUTE_NAME_EXISTS.getCode(), ex.getCode());
        verify(attributeTemplateRepository, never()).save(any(AttributeTemplate.class));
    }

    @Test
    void createShouldRejectBlankName() {
        // Arrange
        AttributeTemplate blank = template("   ");

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.create(blank));

        // Assert
        assertEquals(ProductServiceErrorCode.PARAM_ERROR.getCode(), ex.getCode());
        verifyNoInteractions(attributeTemplateRepository);
    }

    @Test
    void getByIdShouldThrowWhenAttributeMissing() {
        // Arrange
        when(attributeTemplateRepository.findById(ATTRIBUTE_ID)).thenReturn(Optional.empty());

        // Act
        BizException ex = assertThrows(BizException.class, () -> facade.getById(ATTRIBUTE_ID));

        // Assert
        assertEquals(ProductServiceErrorCode.NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    void getByIdShouldReturnAttribute() {
        // Arrange
        AttributeTemplate template = template(NAME);
        when(attributeTemplateRepository.findById(ATTRIBUTE_ID)).thenReturn(Optional.of(template));

        // Act / Assert
        assertSame(template, facade.getById(ATTRIBUTE_ID));
    }

    @Test
    void findByIdsShouldReturnEmptyWithoutQuery() {
        // Act
        assertTrue(facade.findByIds(List.of()).isEmpty());

        // Assert
        verifyNoInteractions(attributeTemplateRepository);
    }

    @Test
    void findByIdsShouldFilterNullsAndDuplicates() {
        // Arrange
        when(attributeTemplateRepository.findByIds(List.of(1L, 2L)))
                .thenReturn(List.of(template(NAME)));

        // Act
        List<AttributeTemplate> result = facade.findByIds(Arrays.asList(1L, 1L, null, 2L));

        // Assert
        assertEquals(1, result.size());
        verify(attributeTemplateRepository).findByIds(List.of(1L, 2L));
    }

    @Test
    void listShouldNormalizeKeyword() {
        // Arrange
        when(attributeTemplateRepository.list(null)).thenReturn(List.of());
        when(attributeTemplateRepository.list("颜")).thenReturn(List.of());

        // Act
        facade.list("   ");
        facade.list("  颜  ");

        // Assert
        verify(attributeTemplateRepository).list(null);
        verify(attributeTemplateRepository).list("颜");
        verify(attributeTemplateRepository, never()).list("   ");
    }
}
