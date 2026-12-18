package com.xingyun.training.product.domain.service;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.domain.model.attribute.AttributeTemplate;
import com.xingyun.training.product.domain.model.category.Category;
import com.xingyun.training.product.domain.model.product.Product;
import com.xingyun.training.product.domain.repository.AttributeTemplateRepository;
import com.xingyun.training.product.domain.repository.CategoryRepository;
import com.xingyun.training.product.domain.repository.ProductRepository;
import com.xingyun.training.product.domain.repository.SkuRepository;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ProductDomainServiceTest {
    @Test
    void publishRejectsMissingRequiredAttribute() {
        // Arrange
        CategoryRepository categories = mock(CategoryRepository.class);
        AttributeTemplateRepository templates = mock(AttributeTemplateRepository.class);
        Category category = new Category();
        category.setId(3L);
        category.setStatus(CommonStatus.ENABLED);
        when(categories.findById(3L)).thenReturn(Optional.of(category));
        AttributeTemplate required = new AttributeTemplate();
        required.setName("颜色");
        required.setRequired(true);
        when(templates.listByCategoryId(3L)).thenReturn(List.of(required));
        Product product = new Product();
        product.setCategoryId(3L);
        product.setAttributes(Map.of());

        // Act
        BizException error = assertThrows(BizException.class, () ->
                new ProductDomainService(categories, templates, mock(ProductRepository.class),
                        mock(SkuRepository.class)).publish(product));

        // Assert
        assertEquals(ErrorCode.ATTRIBUTE_REQUIRED.getCode(), error.getCode());
    }
}
