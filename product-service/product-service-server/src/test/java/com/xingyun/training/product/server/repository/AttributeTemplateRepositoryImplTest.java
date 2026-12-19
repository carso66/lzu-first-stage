package com.xingyun.training.product.server.repository;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.domain.model.attribute.AttributeTemplate;
import com.xingyun.training.product.domain.repository.AttributeTemplateRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** 属性模板仓储集成测试，验证属性选项和布尔标记的数据库映射。 */
@SpringBootTest
@Transactional
class AttributeTemplateRepositoryImplTest {

    @Autowired
    private AttributeTemplateRepository repository;

    private AttributeTemplate newTemplate(Long categoryId, String name) {
        AttributeTemplate template = new AttributeTemplate();
        template.setCategoryId(categoryId);
        template.setName(name);
        template.setOptions(List.of("红色", "蓝色"));
        template.setSkuDimension(true);
        template.setRequired(false);
        return template;
    }

    @Test
    void shouldSaveAndReadBack() {
        AttributeTemplate template = newTemplate(3L, "颜色");

        AttributeTemplate saved = repository.save(template);

        assertNotNull(template.getId());
        assertEquals(template.getId(), saved.getId());
        assertNotNull(saved.getCreatedAt());
        assertEquals(saved.getCreatedAt(), saved.getUpdatedAt());
        assertEquals(0, saved.getVersion());

        AttributeTemplate actual = repository.findById(saved.getId()).orElseThrow();
        assertEquals(saved, actual);
        assertEquals(List.of("红色", "蓝色"), actual.getOptions());
        assertTrue(actual.getSkuDimension());
        assertFalse(actual.getRequired());
    }

    @Test
    void shouldReturnEmptyWhenMissing() {
        assertTrue(repository.findById(-1L).isEmpty());
    }

    @Test
    void shouldFilterByCategoryOrListAll() {
        AttributeTemplate first = repository.save(newTemplate(3L, "颜色"));
        AttributeTemplate second = repository.save(newTemplate(4L, "颜色"));

        assertEquals(List.of(first), repository.listByCategoryId(3L));
        assertEquals(List.of(first, second), repository.listByCategoryId(null));
        assertTrue(repository.listByCategoryId(5L).isEmpty());
    }

    @Test
    void shouldCheckBothCategoryAndName() {
        repository.save(newTemplate(3L, "颜色"));

        assertTrue(repository.existsByCategoryIdAndName(3L, "颜色"));
        assertFalse(repository.existsByCategoryIdAndName(4L, "颜色"));
        assertFalse(repository.existsByCategoryIdAndName(3L, "尺码"));
    }

    @Test
    void shouldRejectTemplateWithId() {
        AttributeTemplate template = newTemplate(3L, "颜色");
        template.setId(10L);

        BizException error = assertThrows(BizException.class,
                () -> repository.save(template));

        assertEquals(ErrorCode.PARAM_ERROR.getCode(), error.getCode());
    }

    @Test
    void shouldRejectNullTemplate() {
        BizException error = assertThrows(BizException.class,
                () -> repository.save(null));

        assertEquals(ErrorCode.PARAM_ERROR.getCode(), error.getCode());
    }
}
