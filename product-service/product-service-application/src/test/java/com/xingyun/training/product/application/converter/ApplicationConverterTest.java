package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.application.domain.request.attribute.AttributeTemplateCreateRequestVO;
import com.xingyun.training.product.application.domain.request.category.CategoryCreateRequestVO;
import com.xingyun.training.product.application.domain.request.category.CategoryUpdateRequestVO;
import com.xingyun.training.product.application.domain.request.product.ProductCreateRequestVO;
import com.xingyun.training.product.application.domain.request.product.SkuRequestVO;
import com.xingyun.training.product.application.domain.request.sku.StockDeductRequestVO;
import com.xingyun.training.product.application.domain.response.attribute.AttributeTemplateVO;
import com.xingyun.training.product.application.domain.response.category.CategoryVO;
import com.xingyun.training.product.application.domain.response.product.ProductVO;
import com.xingyun.training.product.application.domain.response.product.SkuVO;
import com.xingyun.training.product.client.request.AttributeTemplateCreateRequest;
import com.xingyun.training.product.client.request.CategoryCreateRequest;
import com.xingyun.training.product.client.request.CategoryUpdateRequest;
import com.xingyun.training.product.client.request.ProductCreateRequest;
import com.xingyun.training.product.client.request.StockDeductRequest;
import com.xingyun.training.product.client.response.AttributeTemplateResponse;
import com.xingyun.training.product.client.response.CategoryResponse;
import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.client.response.SkuResponse;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.model.attribute.AttributeTemplate;
import com.xingyun.training.product.domain.model.category.Category;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * <p> @description Request/VO/Domain Response 转换器测试，覆盖字段、嵌套、空值与树。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class ApplicationConverterTest {

    @Test
    void requestConvertersMapAllFieldsAndNulls() {
        CategoryCreateRequestVO createVo = new CategoryCreateRequestVO();
        createVo.setParentId(1L);
        createVo.setName("服装");
        createVo.setSort(2);
        CategoryCreateRequest create = CategoryRequestConverter.INSTANCE.toRequest(createVo);
        assertEquals(1L, create.getParentId());
        assertEquals("服装", create.getName());
        assertEquals(2, create.getSort());

        CategoryUpdateRequestVO updateVo = new CategoryUpdateRequestVO();
        updateVo.setParentId(0L);
        updateVo.setName("男装");
        updateVo.setSort(1);
        updateVo.setStatus(1);
        CategoryUpdateRequest update = CategoryRequestConverter.INSTANCE.toRequest(updateVo);
        assertEquals(0L, update.getParentId());
        assertEquals("男装", update.getName());
        assertEquals(1, update.getSort());
        assertEquals(1, update.getStatus());
        assertNull(CategoryRequestConverter.INSTANCE.toRequest((CategoryCreateRequestVO) null));
        assertNull(CategoryRequestConverter.INSTANCE.toRequest((CategoryUpdateRequestVO) null));

        AttributeTemplateCreateRequestVO attrVo = new AttributeTemplateCreateRequestVO();
        attrVo.setCategoryId(2L);
        attrVo.setName("颜色");
        attrVo.setOptions(List.of("白色"));
        attrVo.setSkuDimension(true);
        attrVo.setRequired(true);
        AttributeTemplateCreateRequest attr = AttributeTemplateRequestConverter.INSTANCE.toRequest(attrVo);
        assertEquals(2L, attr.getCategoryId());
        assertEquals("颜色", attr.getName());
        assertEquals(List.of("白色"), attr.getOptions());
        assertTrue(attr.getSkuDimension());
        assertTrue(attr.getRequired());
        assertNull(AttributeTemplateRequestConverter.INSTANCE.toRequest(null));

        SkuRequestVO skuVo = new SkuRequestVO();
        skuVo.setSpec("白色 M 码");
        skuVo.setPrice(9900L);
        skuVo.setStock(10);
        skuVo.setStatus(1);
        ProductCreateRequestVO productVo = new ProductCreateRequestVO();
        productVo.setName("T恤");
        productVo.setCategoryId(2L);
        productVo.setAttributes(Map.of("颜色", "白色"));
        productVo.setSkus(List.of(skuVo));
        ProductCreateRequest product = ProductRequestConverter.INSTANCE.toRequest(productVo);
        assertEquals("T恤", product.getName());
        assertEquals(2L, product.getCategoryId());
        assertEquals("白色", product.getAttributes().get("颜色"));
        assertEquals(1, product.getSkus().size());
        assertEquals("白色 M 码", product.getSkus().get(0).getSpec());
        assertEquals(9900L, product.getSkus().get(0).getPrice());
        assertEquals(10, product.getSkus().get(0).getStock());
        assertEquals(1, product.getSkus().get(0).getStatus());
        assertNull(ProductRequestConverter.INSTANCE.toRequest((ProductCreateRequestVO) null));
        assertNull(ProductRequestConverter.INSTANCE.toSkuRequest(null));

        StockDeductRequestVO deductVo = new StockDeductRequestVO();
        deductVo.setQuantity(2);
        StockDeductRequest deduct = ProductRequestConverter.INSTANCE.toRequest(deductVo);
        assertEquals(2, deduct.getQuantity());
        assertNull(ProductRequestConverter.INSTANCE.toRequest((StockDeductRequestVO) null));
    }

    @Test
    void domainConvertersMapFieldsAndNulls() {
        Category category = new Category();
        category.setId(1L);
        category.setParentId(0L);
        category.setName("服装");
        category.setLevel(1);
        category.setSort(0);
        category.setStatus(CommonStatus.ENABLED);
        CategoryResponse categoryResponse = CategoryConverter.INSTANCE.toResponse(category);
        assertEquals(1, categoryResponse.getStatus());
        assertEquals("服装", categoryResponse.getName());
        assertNull(CategoryConverter.INSTANCE.toResponse(null));

        AttributeTemplate template = new AttributeTemplate();
        template.setId(2L);
        template.setCategoryId(1L);
        template.setName("颜色");
        template.setOptions(List.of("白色"));
        template.setSkuDimension(true);
        template.setRequired(false);
        AttributeTemplateResponse attrResponse = AttributeTemplateConverter.INSTANCE.toResponse(template);
        assertEquals(2L, attrResponse.getId());
        assertEquals("颜色", attrResponse.getName());
        assertEquals(List.of("白色"), attrResponse.getOptions());
        assertNull(AttributeTemplateConverter.INSTANCE.toResponse(null));
    }

    @Test
    void voConvertersMapFieldsNestedSkuAndTree() {
        CategoryResponse root = new CategoryResponse();
        root.setId(1L);
        root.setName("服装");
        root.setStatus(1);
        CategoryResponse child = new CategoryResponse();
        child.setId(2L);
        child.setName("上衣");
        root.setChildren(List.of(child));
        CategoryVO rootVo = CategoryVOConverter.INSTANCE.toVO(root);
        assertEquals("服装", rootVo.getName());
        assertEquals(1, rootVo.getChildren().size());
        assertEquals("上衣", rootVo.getChildren().get(0).getName());
        assertEquals(1, CategoryVOConverter.INSTANCE.toVOList(List.of(root)).size());
        assertNull(CategoryVOConverter.INSTANCE.toVO(null));
        assertNull(CategoryVOConverter.INSTANCE.toVOList(null));

        AttributeTemplateResponse attr = new AttributeTemplateResponse();
        attr.setId(3L);
        attr.setName("颜色");
        attr.setOptions(List.of("白色"));
        attr.setSkuDimension(true);
        attr.setRequired(true);
        AttributeTemplateVO attrVo = AttributeTemplateVOConverter.INSTANCE.toVO(attr);
        assertEquals("颜色", attrVo.getName());
        assertEquals(1, AttributeTemplateVOConverter.INSTANCE.toVOList(List.of(attr)).size());
        assertNull(AttributeTemplateVOConverter.INSTANCE.toVO(null));

        SkuResponse sku = new SkuResponse();
        sku.setId(10L);
        sku.setProductId(9L);
        sku.setSpec("白色 M 码");
        sku.setPrice(9900L);
        sku.setStock(5);
        sku.setStatus(1);
        sku.setProductStatus(ProductStatus.ON.name());
        sku.setAvailable(true);
        ProductResponse product = new ProductResponse();
        product.setId(9L);
        product.setName("T恤");
        product.setStatus(ProductStatus.ON.name());
        product.setAttributes(Map.of("颜色", "白色"));
        product.setSkus(List.of(sku));
        ProductVO productVo = ProductVOConverter.INSTANCE.toVO(product);
        assertEquals("T恤", productVo.getName());
        assertEquals(1, productVo.getSkus().size());
        SkuVO skuVo = productVo.getSkus().get(0);
        assertEquals("白色 M 码", skuVo.getSpec());
        assertEquals("ON", skuVo.getProductStatus());
        assertTrue(skuVo.getAvailable());
        assertEquals(1, ProductVOConverter.INSTANCE.toVOList(List.of(product)).size());
        assertEquals(10L, ProductVOConverter.INSTANCE.toSkuVO(sku).getId());
        assertNull(ProductVOConverter.INSTANCE.toVO(null));
        assertNull(ProductVOConverter.INSTANCE.toVOList(null));
        assertNull(ProductVOConverter.INSTANCE.toSkuVO(null));
    }
}
