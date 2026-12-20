package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.application.domain.request.AttributeTemplateCreateRequestVO;
import com.xingyun.training.product.application.domain.request.CategoryCreateRequestVO;
import com.xingyun.training.product.application.domain.request.CategoryUpdateRequestVO;
import com.xingyun.training.product.application.domain.request.ProductCreateRequestVO;
import com.xingyun.training.product.application.domain.request.SkuRequestVO;
import com.xingyun.training.product.application.domain.request.StockDeductRequestVO;
import com.xingyun.training.product.application.domain.response.AttributeTemplateResponseVO;
import com.xingyun.training.product.application.domain.response.CategoryResponseVO;
import com.xingyun.training.product.application.domain.response.ProductResponseVO;
import com.xingyun.training.product.application.domain.response.SkuResponseVO;
import com.xingyun.training.product.client.response.AttributeTemplateResponse;
import com.xingyun.training.product.client.response.CategoryResponse;
import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.client.response.SkuResponse;
import com.xingyun.training.product.common.api.PageResult;
import com.xingyun.training.product.common.domain.dto.sku.SkuDTO;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.model.attribute.AttributeTemplate;
import com.xingyun.training.product.domain.model.category.Category;
import com.xingyun.training.product.domain.model.product.Product;
import com.xingyun.training.product.domain.model.product.Sku;
import com.xingyun.training.product.domain.model.product.valueobject.Price;
import com.xingyun.training.product.domain.model.product.valueobject.Stock;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ProductWebConverterTest {
    private final ProductRequestConverter requests = ProductRequestConverter.INSTANCE;
    private final ProductVOConverter responses = ProductVOConverter.INSTANCE;
    private final ProductConverter products = ProductConverter.INSTANCE;

    @Test
    void shouldMapCategoryCommandsAndNestedChildren() {
        // Arrange
        CategoryCreateRequestVO create = new CategoryCreateRequestVO();
        create.setParentId(0L);
        create.setName("服装");
        create.setSort(2);
        create.setStatus(1);
        CategoryUpdateRequestVO change = new CategoryUpdateRequestVO();
        change.setParentId(5L);
        Category root = new Category();
        root.setId(5L);
        root.setName("服装");
        root.setStatus(CommonStatus.ENABLED);
        CategoryResponse child = new CategoryResponse();
        child.setName("上衣");
        // Act
        var request = requests.toRequest(create);
        var update = requests.toRequest(change);
        CategoryResponse response = CategoryConverter.INSTANCE.toResponse(root);
        response.getChildren().add(child);
        CategoryResponseVO tree = responses.toTree(List.of(response)).getFirst();
        // Assert
        assertEquals("服装", request.getName());
        assertEquals(2, request.getSort());
        assertEquals(0L, request.getParentId());
        assertEquals(5L, update.getParentId());
        assertNull(update.getName());
        assertEquals(1, tree.getStatus());
        assertEquals("上衣", tree.getChildren().getFirst().getName());
    }

    @Test
    void shouldMapTemplateOptionsAndSeparateFlags() {
        // Arrange
        var input = new AttributeTemplateCreateRequestVO();
        input.setOptions(List.of("纯棉", "羊毛"));
        input.setRequired(true);
        input.setSkuDimension(false);
        var template = new AttributeTemplate();
        template.setOptions(input.getOptions());
        template.setRequired(true);
        template.setSkuDimension(false);
        // Act
        var request = requests.toRequest(input);
        var result = AttributeTemplateConverter.INSTANCE.toResponse(template);
        AttributeTemplateResponseVO vo = responses.toTemplates(List.of(result)).getFirst();
        // Assert
        assertEquals(request.getOptions(), vo.getOptions());
        assertNotSame(input.getOptions(), request.getOptions());
        assertTrue(vo.getRequired());
        assertFalse(vo.getSkuDimension());
    }

    @Test
    void shouldMapProductAndNestedSkuWithoutConvertingCentsToYuan() {
        // Arrange
        var input = new ProductCreateRequestVO();
        var spec = new SkuRequestVO();
        spec.setSpec("红色-M");
        spec.setPrice(9900L);
        spec.setStock(1);
        input.setSkus(List.of(spec));
        input.setAttributes(Map.of("颜色", "红色"));
        Sku sku = new Sku();
        sku.setId(8L);
        sku.setProductId(2L);
        sku.setPrice(Price.of(9900L));
        sku.setStock(Stock.of(0));
        sku.setStatus(1);
        Product product = new Product();
        product.setId(2L);
        product.setStatus(ProductStatus.ON);
        product.setAttributes(input.getAttributes());
        product.setSkus(List.of(sku));
        // Act
        var request = requests.toRequest(input);
        var item = products.toResponse(product);
        var page = responses.toPage(PageResult.of(List.of(item), 21, 3, 10));
        ProductResponseVO detail = page.getList().getFirst();
        SkuResponseVO internal = responses.toVO(products.toSkuResponse(sku));
        // Assert
        assertEquals(9900L, request.getSkus().getFirst().getPrice());
        assertEquals(1, request.getSkus().getFirst().getStock());
        assertEquals("红色-M", request.getSkus().getFirst().getSpec());
        assertEquals(21, page.getTotal());
        assertEquals(3, page.getPage());
        assertEquals(10, page.getSize());
        assertEquals("ON", detail.getStatus());
        assertEquals(request.getAttributes(), detail.getAttributes());
        assertEquals(internal, detail.getSkus().getFirst());
        assertEquals(8L, internal.getId());
        assertEquals(2L, internal.getProductId());
        assertEquals(9900L, internal.getPrice());
        assertEquals(0, internal.getStock());
        assertEquals(1, internal.getStatus());
    }

    @Test
    void shouldMapQuantity() {
        // Arrange
        StockDeductRequestVO vo = new StockDeductRequestVO();
        vo.setQuantity(2);
        // Act
        var request = requests.toRequest(vo);
        // Assert
        assertEquals(2, request.getQuantity());
    }

    @Test
    void shouldPreserveNullFieldsAndLists() {
        // Arrange
        var category = new Category();
        var template = new AttributeTemplate();
        var input = new ProductCreateRequestVO();
        // Act
        var request = requests.toRequest(input);
        var product = responses.toVO(products.toResponse(new Product()));
        var attributes = responses.toVO(AttributeTemplateConverter.INSTANCE.toResponse(template));
        var sku = products.toSkuResponse(new Sku());
        // Assert
        assertNull(CategoryConverter.INSTANCE.toResponse(category).getStatus());
        assertNull(requests.toRequest(new AttributeTemplateCreateRequestVO()).getOptions());
        assertNull(request.getAttributes());
        assertNull(request.getSkus());
        assertNull(product.getAttributes());
        assertNull(product.getStatus());
        assertNull(product.getSkus());
        assertNull(attributes.getOptions());
        assertNull(sku.getPrice());
        assertNull(sku.getStock());
        assertNull(responses.toPage(new PageResult<>()).getList());
    }

    @Test
    void shouldHandleNullInputs() {
        assertNull(CategoryConverter.INSTANCE.toResponse(null));
        assertNull(AttributeTemplateConverter.INSTANCE.toResponse(null));
        assertNull(products.toResponse(null));
        assertNull(products.toSkuDTO(null));
        assertNull(products.toSkuResponse(null));
        assertNull(requests.toRequest((CategoryCreateRequestVO) null));
        assertNull(requests.toRequest((CategoryUpdateRequestVO) null));
        assertNull(requests.toRequest((AttributeTemplateCreateRequestVO) null));
        assertNull(requests.toRequest((ProductCreateRequestVO) null));
        assertNull(requests.toRequest((SkuRequestVO) null));
        assertNull(requests.toRequest((StockDeductRequestVO) null));
        assertNull(responses.toVO((AttributeTemplateResponse) null));
        assertNull(responses.toVO((CategoryResponse) null));
        assertNull(responses.toVO((ProductResponse) null));
        assertNull(responses.toVO((SkuResponse) null));
        assertNull(responses.toVO((SkuDTO) null));
        assertNull(responses.toPage(null));
        assertNull(responses.toTree(null));
        assertNull(responses.toTemplates(null));
    }
}
