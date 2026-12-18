package com.xingyun.training.product.server;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.domain.model.BaseEntity;
import com.xingyun.training.product.domain.model.attribute.AttributeTemplate;
import com.xingyun.training.product.domain.model.category.Category;
import com.xingyun.training.product.domain.repository.AttributeTemplateRepository;
import com.xingyun.training.product.domain.repository.CategoryRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 用独立的 H2 库验证属性模板的查询和保存。每个测试结束后回滚测试数据。
 *
 * @author 唐荣君
 * @date 2026-12-18
 */
@SpringBootTest(properties =
        "spring.datasource.url=jdbc:h2:mem:attribute_template_repository_test;MODE=MySQL;DATABASE_TO_LOWER=TRUE")
@Transactional
class AttributeTemplateRepositoryIntegrationTest {

    @Autowired
    private AttributeTemplateRepository repository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Test
    void saveFillsGeneratedIdAndFindByIdRestoresOptionsAndFlags() {
        // Arrange
        Long categoryId = saveCategory("T 恤");
        AttributeTemplate template = newTemplate(categoryId, "颜色");
        template.setOptions(List.of("红色,亮面", "蓝色"));
        template.setSkuDimension(false);
        template.setRequired(true);

        // Act
        AttributeTemplate saved = repository.save(template);
        AttributeTemplate stored = repository.findById(saved.getId()).orElseThrow();

        // Assert
        assertSame(template, saved);
        assertNotNull(saved.getId());
        assertNotNull(stored.getCreatedAt());
        assertEquals(stored.getCreatedAt(), stored.getUpdatedAt());
        assertEquals(BaseEntity.INITIAL_VERSION, stored.getVersion());
        assertEquals(List.of("红色,亮面", "蓝色"), stored.getOptions());
        assertEquals(false, stored.getSkuDimension());
        assertEquals(true, stored.getRequired());
        assertEquals(saved, stored);
        assertTrue(repository.findById(Long.MAX_VALUE).isEmpty());
    }

    @Test
    void listCanReturnAllTemplatesOrOnlyOneCategory() {
        // Arrange
        Long shirts = saveCategory("T 恤");
        Long shoes = saveCategory("鞋");
        Long hats = saveCategory("帽子");
        AttributeTemplate shirtColor = repository.save(newTemplate(shirts, "颜色"));
        AttributeTemplate shoeColor = repository.save(newTemplate(shoes, "颜色"));
        AttributeTemplate shirtSize = repository.save(newTemplate(shirts, "尺码"));

        // Act
        List<AttributeTemplate> all = repository.findAll();
        List<AttributeTemplate> shirtTemplates = repository.listByCategoryId(shirts);
        List<AttributeTemplate> hatTemplates = repository.listByCategoryId(hats);

        // Assert
        assertEquals(List.of(shirtColor, shoeColor, shirtSize), all);
        assertEquals(List.of(shirtColor, shirtSize), shirtTemplates);
        assertTrue(hatTemplates.isEmpty());
    }

    @Test
    void nameCheckLooksAtBothCategoryAndName() {
        // Arrange
        Long shirts = saveCategory("T 恤");
        Long shoes = saveCategory("鞋");
        repository.save(newTemplate(shirts, "颜色"));

        // Act
        boolean sameNameInSameCategory = repository.existsByCategoryIdAndName(shirts, "颜色");
        boolean sameNameInOtherCategory = repository.existsByCategoryIdAndName(shoes, "颜色");
        boolean otherNameInSameCategory = repository.existsByCategoryIdAndName(shirts, "尺码");

        // Assert
        assertTrue(sameNameInSameCategory);
        assertFalse(sameNameInOtherCategory);
        assertFalse(otherNameInSameCategory);
    }

    @Test
    void databaseRejectsDuplicateNameOnlyWithinSameCategory() {
        // Arrange
        Long shirts = saveCategory("T 恤");
        Long shoes = saveCategory("鞋");
        repository.save(newTemplate(shirts, "颜色"));

        // Act
        AttributeTemplate otherCategory = repository.save(newTemplate(shoes, "颜色"));
        DuplicateKeyException error = assertThrows(DuplicateKeyException.class,
                () -> repository.save(newTemplate(shirts, "颜色")));

        // Assert
        assertNotNull(otherCategory.getId());
        String causeMessage = error.getMostSpecificCause().getMessage().toLowerCase(Locale.ROOT);
        assertTrue(causeMessage.contains("uk_attribute_category_name"));
    }

    @Test
    void saveRejectsATemplateThatAlreadyHasAnId() {
        // Arrange
        Long categoryId = saveCategory("T 恤");
        AttributeTemplate template = repository.save(newTemplate(categoryId, "颜色"));

        // Act
        BizException error = assertThrows(BizException.class, () -> repository.save(template));

        // Assert
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), error.getCode());
        assertEquals(List.of(template), repository.listByCategoryId(categoryId));
    }

    /** 保存一个测试用的根类目，给模板提供真实的类目 ID。 */
    private Long saveCategory(String name) {
        Category category = new Category();
        category.setParentId(0L);
        category.setName(name);
        category.setLevel(1);
        category.setSort(0);
        category.setStatus(CommonStatus.ENABLED);
        return categoryRepository.save(category).getId();
    }

    /** 准备一条尚未入库、暂时没有可选值的模板。 */
    private AttributeTemplate newTemplate(Long categoryId, String name) {
        AttributeTemplate template = new AttributeTemplate();
        template.setCategoryId(categoryId);
        template.setName(name);
        template.setOptions(List.of());
        template.setSkuDimension(false);
        template.setRequired(false);
        return template;
    }
}
