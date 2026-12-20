package com.xingyun.training.product.server.facade;

import com.xingyun.training.product.application.facade.domain.AttributeTemplateDomainFacade;
import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.domain.model.attribute.AttributeTemplate;
import com.xingyun.training.product.domain.model.category.Category;
import com.xingyun.training.product.domain.service.AttributeTemplateDomainService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class AttributeTemplateDomainFacadeTest {

    @Autowired
    private AttributeTemplateDomainFacade templates;

    @Autowired
    private CategoryDomainFacade categories;

    private Long createCategory(String name) {
        Category category = new Category();
        category.setName(name);
        category.setParentId(0L);
        category.setLevel(1);
        category.setSort(0);
        category.setStatus(CommonStatus.ENABLED);
        return categories.create(category).getId();
    }

    private AttributeTemplate createTemplate(Long categoryId, String name, List<String> options,
                                             boolean required, boolean skuDimension) {
        AttributeTemplate template = new AttributeTemplate();
        template.setCategoryId(categoryId);
        template.setName(name);
        template.setOptions(options);
        template.setRequired(required);
        template.setSkuDimension(skuDimension);
        return templates.create(template);
    }

    @Test
    void shouldListRequiredSpecsAndOptionalMaterialByCategory() {
        Long shirtId = createCategory("T恤");
        Long coatId = createCategory("外套");
        AttributeTemplate color = createTemplate(shirtId, "颜色", List.of("红", "蓝"), true, true);
        AttributeTemplate size = createTemplate(shirtId, "尺码", List.of("M", "L"), true, true);
        AttributeTemplate material = createTemplate(shirtId, "面料", List.of("纯棉"), false, false);
        createTemplate(coatId, "颜色", List.of("黑"), true, true);

        assertNotNull(color.getId());
        assertEquals(List.of(color, size, material), templates.listByCategoryId(shirtId));
        assertEquals(4, templates.listByCategoryId(null).size());
    }

    @Test
    void shouldRestrictDuplicateNamesToTheSameCategory() {
        Long shirtId = createCategory("T恤");
        Long coatId = createCategory("外套");
        createTemplate(shirtId, "颜色", List.of("红"), true, true);

        boolean exists = templates.existsByCategoryIdAndName(shirtId, "颜色");
        BizException error = assertThrows(BizException.class,
                () -> AttributeTemplateDomainService.assertNameUnique(exists));
        assertEquals(ErrorCode.CONFLICT.getCode(), error.getCode());
        assertFalse(templates.existsByCategoryIdAndName(coatId, "颜色"));
        assertFalse(templates.existsByCategoryIdAndName(shirtId, "尺码"));
    }
}
