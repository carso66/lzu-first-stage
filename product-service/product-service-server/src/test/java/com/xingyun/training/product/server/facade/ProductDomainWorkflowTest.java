package com.xingyun.training.product.server.facade;

import com.xingyun.training.product.application.facade.domain.AttributeTemplateDomainFacade;
import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.application.facade.domain.ProductDomainFacade;
import com.xingyun.training.product.application.facade.domain.SkuDomainFacade;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.model.attribute.AttributeTemplate;
import com.xingyun.training.product.domain.model.category.Category;
import com.xingyun.training.product.domain.model.product.Product;
import com.xingyun.training.product.domain.model.product.Sku;
import com.xingyun.training.product.domain.model.product.valueobject.Price;
import com.xingyun.training.product.domain.model.product.valueobject.Stock;
import com.xingyun.training.product.domain.service.AttributeTemplateDomainService;
import com.xingyun.training.product.domain.service.CategoryDomainService;
import com.xingyun.training.product.domain.service.ProductDomainService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** 第 9 步综合测试。直接组合领域规则和门面，测试结束后回滚 H2 数据。 */
@SpringBootTest
@Transactional
class ProductDomainWorkflowTest {

    @Autowired
    private CategoryDomainFacade categories;
    @Autowired
    private AttributeTemplateDomainFacade templates;
    @Autowired
    private ProductDomainFacade products;
    @Autowired
    private SkuDomainFacade skus;

    @Test
    void shouldPublishListDeductAndTakeShirtOffShelf() {
        Category clothing = createCategory(null, "服装");
        Category tops = createCategory(clothing, "上衣");
        Category shirts = createCategory(tops, "T恤");
        Long categoryId = shirts.getId();
        assertEquals(3, categories.getById(categoryId).getLevel());

        createTemplate(categoryId, "颜色", List.of("红色", "蓝色"), true);
        createTemplate(categoryId, "尺码", List.of("M", "L"), true);
        createTemplate(categoryId, "面料", List.of("纯棉"), false);
        List<AttributeTemplate> rules = templates.listByCategoryId(categoryId);
        assertEquals(3, rules.size());

        Product shirt = new Product();
        shirt.setName("纯棉短袖 T恤");
        shirt.setCategoryId(categoryId);
        shirt.setAttributes(Map.of("颜色", "红色、蓝色", "尺码", "M、L"));
        shirt.setSkus(List.of(sku("红色-M", 1), sku("蓝色-L", 10)));
        ProductDomainService.validateForPublish(shirt, shirts, rules);
        Long productId = products.create(shirt).getId();

        // 上架前重新读取草稿和当前规则，不能沿用发布时的旧数据。
        Product draft = products.getById(productId);
        assertEquals(ProductStatus.DRAFT, draft.getStatus());
        ProductDomainService.validateForOnShelf(draft, categories.getById(categoryId),
                templates.listByCategoryId(categoryId));
        products.updateStatus(productId, ProductStatus.ON);

        Product detail = products.getById(productId);
        assertEquals(ProductStatus.ON, detail.getStatus());
        assertEquals(2, detail.getSkus().size());
        var page = products.page(1, 10, "纯棉", ProductStatus.ON, categoryId);
        assertEquals(1, page.getTotal());
        assertEquals(detail.getSkus(), page.getList().getFirst().getSkus());

        Long red = detail.getSkus().getFirst().getId();
        Long blue = detail.getSkus().getLast().getId();
        assertEquals(9900L, skus.getById(red).getPrice().getValue());
        assertEquals(1, skus.getById(red).getStock().getValue());
        assertTrue(skus.deductStock(red, 1));
        assertEquals(0, skus.getById(red).getStock().getValue());
        assertEquals(10, skus.getById(blue).getStock().getValue());

        products.updateStatus(productId, ProductStatus.OFF);
        assertEquals(ProductStatus.OFF, products.getById(productId).getStatus());
        assertEquals(0, products.page(1, 10, "纯棉", ProductStatus.ON, categoryId).getTotal());
        assertEquals(1, products.page(1, 10, "纯棉", ProductStatus.OFF, categoryId).getTotal());
    }

    private Category createCategory(Category parent, String name) {
        if (parent != null) {
            CategoryDomainService.assertEnabled(parent);
        }
        Long parentId = parent == null ? 0L : parent.getId();
        CategoryDomainService.assertNameUnique(categories.existsSiblingName(parentId, name, null));
        Category category = new Category();
        category.setParentId(parentId);
        category.setLevel(CategoryDomainService.calculateLevel(parent));
        category.setName(name);
        category.setSort(1);
        category.setStatus(CommonStatus.ENABLED);
        return categories.create(category);
    }

    private void createTemplate(Long categoryId, String name, List<String> options, boolean requiredSpec) {
        AttributeTemplateDomainService.assertNameUnique(templates.existsByCategoryIdAndName(categoryId, name));
        AttributeTemplate template = new AttributeTemplate();
        template.setCategoryId(categoryId);
        template.setName(name);
        template.setOptions(options);
        template.setSkuDimension(requiredSpec);
        template.setRequired(requiredSpec);
        templates.create(template);
    }

    private Sku sku(String spec, int stock) {
        Sku sku = new Sku();
        sku.setSpec(spec);
        sku.setPrice(Price.of(9900L));
        sku.setStock(Stock.of(stock));
        return sku;
    }
}
