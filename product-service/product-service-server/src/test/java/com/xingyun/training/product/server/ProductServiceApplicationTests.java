package com.xingyun.training.product.server;

import com.xingyun.training.product.infrastructure.db.entity.AttributeTemplatePO;
import com.xingyun.training.product.infrastructure.db.entity.CategoryPO;
import com.xingyun.training.product.infrastructure.db.entity.SkuPO;
import com.xingyun.training.product.infrastructure.db.mapper.AttributeTemplateMapper;
import com.xingyun.training.product.infrastructure.db.mapper.CategoryMapper;
import com.xingyun.training.product.infrastructure.db.mapper.SkuMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * <p> @description 验证 MyBatis Mapper 注册、字段映射和商品库约束。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
@SpringBootTest
@Transactional
class ProductServiceApplicationTests {

    @Autowired
    private RequestMappingHandlerMapping requestMappingHandlerMapping;

    @Autowired
    private CategoryMapper categoryMapper;

    @Autowired
    private AttributeTemplateMapper attributeTemplateMapper;

    @Autowired
    private SkuMapper skuMapper;

    /** 核对商品服务已有的全部 HTTP 方法和路径。 */
    @Test
    void registersAllProductRoutesOnControllers() {
        // Arrange
        Set<String> expected = Set.of(
                "POST /api/categories",
                "PUT /api/categories/{id}",
                "GET /api/categories/tree",
                "POST /api/attribute-templates",
                "GET /api/attribute-templates",
                "POST /api/products",
                "GET /api/products/{id}",
                "GET /api/products/page",
                "PUT /api/products/{id}/on",
                "PUT /api/products/{id}/off",
                "GET /internal/skus/{skuId}",
                "POST /internal/skus/{skuId}/deduct",
                "POST /internal/skus/{skuId}/restore");

        // Act
        Set<String> actual = new HashSet<>();
        requestMappingHandlerMapping.getHandlerMethods().forEach((mapping, handler) -> {
            if (handler.getBeanType().getPackageName().endsWith(".application.controller")) {
                for (var method : mapping.getMethodsCondition().getMethods()) {
                    for (String pattern : mapping.getPatternValues()) {
                        actual.add(method + " " + pattern);
                    }
                }
            }
        });

        // Assert
        assertEquals(expected, actual);
    }

    /** 根类目采用默认父级，同级不能重名。 */
    @Test
    void shouldRejectDuplicateRootCategoryNames() {
        // Arrange
        CategoryPO category = new CategoryPO();
        category.setName("服装");
        categoryMapper.insert(category);
        CategoryPO duplicate = new CategoryPO();
        duplicate.setParentId(0L);
        duplicate.setName(category.getName());

        // Act
        CategoryPO saved = categoryMapper.selectById(category.getId());

        // Assert
        assertEquals(0L, saved.getParentId());
        assertThrows(DuplicateKeyException.class, () -> categoryMapper.insert(duplicate));
    }

    /** 属性名称只在同一个类目下唯一，必填标志映射到 required_flag。 */
    @Test
    void shouldEnforceAttributeNameUniquenessWithinCategory() {
        // Arrange
        AttributeTemplatePO template = new AttributeTemplatePO();
        template.setCategoryId(1L);
        template.setName("颜色");
        template.setRequiredFlag(1);
        attributeTemplateMapper.insert(template);
        AttributeTemplatePO other = new AttributeTemplatePO();
        other.setCategoryId(2L);
        other.setName(template.getName());
        AttributeTemplatePO duplicate = new AttributeTemplatePO();
        duplicate.setCategoryId(template.getCategoryId());
        duplicate.setName(template.getName());

        // Act
        int rows = attributeTemplateMapper.insert(other);

        // Assert
        assertEquals(1, rows);
        assertEquals(1, attributeTemplateMapper.selectById(template.getId()).getRequiredFlag());
        assertThrows(DuplicateKeyException.class, () -> attributeTemplateMapper.insert(duplicate));
    }

    /** SKU 的分价和零库存可通过 Mapper 正确读写。 */
    @Test
    void shouldPersistSkuPriceAndZeroStock() {
        // Arrange
        SkuPO sku = new SkuPO();
        sku.setProductId(1L);
        sku.setPrice(9900L);
        sku.setStock(0);

        // Act
        int rows = skuMapper.insert(sku);

        // Assert
        assertEquals(1, rows);
        SkuPO saved = skuMapper.selectById(sku.getId());
        assertEquals(9900L, saved.getPrice());
        assertEquals(0, saved.getStock());
    }
}
