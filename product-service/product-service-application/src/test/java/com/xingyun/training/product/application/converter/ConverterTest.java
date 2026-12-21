package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.application.domain.request.attribute.AttributeTemplateCreateRequestVO;
import com.xingyun.training.product.application.domain.request.category.CategoryCreateRequestVO;
import com.xingyun.training.product.application.domain.request.category.CategoryUpdateRequestVO;
import com.xingyun.training.product.application.domain.request.product.ProductCreateRequestVO;
import com.xingyun.training.product.application.domain.request.product.SkuRequestVO;
import com.xingyun.training.product.application.domain.request.product.StockDeductRequestVO;
import com.xingyun.training.product.client.domain.response.attribute.AttributeTemplateResponse;
import com.xingyun.training.product.client.domain.response.category.CategoryResponse;
import com.xingyun.training.product.client.domain.response.product.ProductResponse;
import com.xingyun.training.product.client.domain.response.product.SkuResponse;
import com.xingyun.training.product.common.domain.dto.PageResult;
import com.xingyun.training.product.common.domain.dto.product.SkuDTO;
import com.xingyun.training.product.common.domain.response.ApiResponse;
import com.xingyun.training.product.common.enums.product.CommonStatusEnum;
import com.xingyun.training.product.common.enums.product.ProductStatusEnum;
import com.xingyun.training.product.common.util.ResponseUtil;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import com.xingyun.training.product.domain.aggregate.product.valueobject.Price;
import com.xingyun.training.product.domain.aggregate.product.valueobject.Stock;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * <p> @description 验证应用层静态 MapStruct Converter 全字段与空值分支。
 *
 * @author : 李松岩
 * @date : 2026-12-17
 **/
class ConverterTest {

    @Test
    void convertsCategoryAndHandlesNulls() {
        // Arrange
        Category category = new Category();
        category.setId(3L);
        category.setParentId(2L);
        category.setName("T恤");
        category.setLevel(3);
        category.setSort(10);
        category.setStatus(CommonStatusEnum.ENABLED);

        // Act
        CategoryResponse response = CategoryConverter.INSTANCE.toResponse(category);
        CategoryResponse nullResponse = CategoryConverter.INSTANCE.toResponse(null);
        Integer nullStatus = CategoryConverter.INSTANCE.mapStatus(null);

        // Assert
        assertEquals(3L, response.getId());
        assertEquals(2L, response.getParentId());
        assertEquals("T恤", response.getName());
        assertEquals(3, response.getLevel());
        assertEquals(10, response.getSort());
        assertEquals(1, response.getStatus());
        assertNotNull(response.getChildren());
        assertTrue(response.getChildren().isEmpty());
        assertNull(nullResponse);
        assertNull(nullStatus);
    }

    @Test
    void convertsAttributeTemplateAndHandlesNull() {
        // Arrange
        AttributeTemplate template = new AttributeTemplate();
        template.setId(5L);
        template.setCategoryId(3L);
        template.setName("颜色");
        template.setOptions(List.of("白色", "黑色"));
        template.setSkuDimension(true);
        template.setRequired(true);

        AttributeTemplate noOptionsTemplate = new AttributeTemplate();
        noOptionsTemplate.setId(6L);

        // Act
        AttributeTemplateResponse response = AttributeTemplateConverter.INSTANCE.toResponse(template);
        AttributeTemplateResponse noOptionsResponse = AttributeTemplateConverter.INSTANCE.toResponse(noOptionsTemplate);
        AttributeTemplateResponse nullResponse = AttributeTemplateConverter.INSTANCE.toResponse(null);

        // Assert
        assertEquals(5L, response.getId());
        assertEquals(3L, response.getCategoryId());
        assertEquals("颜色", response.getName());
        assertEquals(List.of("白色", "黑色"), response.getOptions());
        assertTrue(response.getSkuDimension());
        assertTrue(response.getRequired());
        assertNull(noOptionsResponse.getOptions());
        assertNull(nullResponse);
    }

    @Test
    void convertsProductAndSkuAndHandlesNulls() {
        // Arrange
        Sku sku = new Sku();
        sku.setId(11L);
        sku.setProductId(7L);
        sku.setSpec("白色 M 码");
        sku.setPrice(Price.of(9900L));
        sku.setStock(Stock.of(5));
        sku.setStatus(CommonStatusEnum.DISABLED);

        Product product = new Product();
        product.setId(7L);
        product.setName("纯棉短袖 T 恤");
        product.setCategoryId(3L);
        product.setStatus(ProductStatusEnum.ON);
        product.setAttributes(Map.of("颜色", "白色"));
        product.setSkus(List.of(sku));

        Product sparseProduct = new Product();
        sparseProduct.setId(8L);
        sparseProduct.setSkus(Collections.singletonList(null));

        // Act
        ProductResponse productResponse = ProductConverter.INSTANCE.toResponse(product);
        ProductResponse sparseResponse = ProductConverter.INSTANCE.toResponse(sparseProduct);
        SkuResponse skuResponse = ProductConverter.INSTANCE.toSkuResponse(sku);

        // Assert
        assertEquals(7L, productResponse.getId());
        assertEquals("纯棉短袖 T 恤", productResponse.getName());
        assertEquals(3L, productResponse.getCategoryId());
        assertEquals("ON", productResponse.getStatus());
        assertEquals(Map.of("颜色", "白色"), productResponse.getAttributes());
        assertEquals(1, productResponse.getSkus().size());
        SkuDTO dto = productResponse.getSkus().get(0);
        assertEquals(11L, dto.getId());
        assertEquals(7L, dto.getProductId());
        assertEquals("白色 M 码", dto.getSpec());
        assertEquals(9900L, dto.getPrice());
        assertEquals(5, dto.getStock());
        assertEquals(0, dto.getStatus());
        assertEquals(11L, skuResponse.getId());
        assertEquals(9900L, skuResponse.getPrice());
        assertEquals(5, skuResponse.getStock());
        assertEquals(0, skuResponse.getStatus());
        assertNull(sparseResponse.getAttributes());
        assertNull(sparseResponse.getSkus().get(0));
        assertNull(ProductConverter.INSTANCE.toResponse(null));
        assertNull(ProductConverter.INSTANCE.toSkuDto(null));
        assertNull(ProductConverter.INSTANCE.toSkuResponse(null));
        assertNull(ProductConverter.INSTANCE.mapProductStatus(null));
        assertNull(ProductConverter.INSTANCE.mapPrice(null));
        assertNull(ProductConverter.INSTANCE.mapStock(null));
        assertNull(ProductConverter.INSTANCE.mapCommonStatus(null));
    }

    @Test
    void convertsRequestAndResponseVos() {
        // Arrange
        CategoryCreateRequestVO catCreateVo = new CategoryCreateRequestVO();
        catCreateVo.setParentId(0L);
        catCreateVo.setName("服装");
        catCreateVo.setSort(1);
        catCreateVo.setStatus(1);

        CategoryUpdateRequestVO catUpdateVo = new CategoryUpdateRequestVO();
        catUpdateVo.setName("男装");

        AttributeTemplateCreateRequestVO attrVo = new AttributeTemplateCreateRequestVO();
        attrVo.setCategoryId(3L);
        attrVo.setName("尺码");
        attrVo.setOptions(List.of("M", "L"));
        attrVo.setSkuDimension(true);
        attrVo.setRequired(true);

        SkuRequestVO skuVo = new SkuRequestVO();
        skuVo.setSpec("白色 M");
        skuVo.setPrice(9900L);
        skuVo.setStock(1);

        ProductCreateRequestVO prodVo = new ProductCreateRequestVO();
        prodVo.setName("T恤");
        prodVo.setCategoryId(3L);
        prodVo.setAttributes(Map.of("颜色", "白色"));
        prodVo.setSkus(List.of(skuVo));

        StockDeductRequestVO deductVo = new StockDeductRequestVO();
        deductVo.setQuantity(1);

        CategoryResponse catResp = new CategoryResponse();
        catResp.setId(1L);
        AttributeTemplateResponse attrResp = new AttributeTemplateResponse();
        attrResp.setId(2L);
        ProductResponse prodResp = new ProductResponse();
        prodResp.setId(3L);
        SkuResponse skuResp = new SkuResponse();
        skuResp.setId(4L);

        // Act
        var catCreateReq = CategoryRequestConverter.INSTANCE.toRequest(catCreateVo);
        var catUpdateReq = CategoryRequestConverter.INSTANCE.toRequest(catUpdateVo);
        var attrReq = AttributeTemplateRequestConverter.INSTANCE.toRequest(attrVo);
        var prodReq = ProductRequestConverter.INSTANCE.toRequest(prodVo);
        var deductReq = ProductRequestConverter.INSTANCE.toRequest(deductVo);
        var catVoResp = CategoryVOConverter.INSTANCE.toResponse(ResponseUtil.success(catResp));
        var catTreeVoResp = CategoryVOConverter.INSTANCE.toListResponse(ResponseUtil.success(List.of(catResp)));
        var attrVoResp = AttributeTemplateVOConverter.INSTANCE.toResponse(ResponseUtil.success(attrResp));
        var attrListVoResp = AttributeTemplateVOConverter.INSTANCE.toListResponse(ResponseUtil.success(List.of(attrResp)));
        var prodVoResp = ProductVOConverter.INSTANCE.toResponse(ResponseUtil.success(prodResp));
        var prodPageVoResp = ProductVOConverter.INSTANCE.toPageResponse(ResponseUtil.success(PageResult.of(List.of(prodResp), 1L, 1, 10)));
        var skuVoResp = ProductVOConverter.INSTANCE.toSkuResponse(ResponseUtil.success(skuResp));

        // Assert
        assertEquals("服装", catCreateReq.getName());
        assertEquals("男装", catUpdateReq.getName());
        assertEquals("尺码", attrReq.getName());
        assertEquals(9900L, prodReq.getSkus().get(0).getPrice());
        assertEquals(1, deductReq.getQuantity());
        assertEquals(1L, catVoResp.getData().getId());
        assertEquals(1, catTreeVoResp.getData().size());
        assertEquals(2L, attrVoResp.getData().getId());
        assertEquals(1, attrListVoResp.getData().size());
        assertEquals(3L, prodVoResp.getData().getId());
        assertEquals(1L, prodPageVoResp.getData().getTotal());
        assertEquals(4L, skuVoResp.getData().getId());
    }

    @Test
    void handlesNullsAcrossAllRequestAndVoConverters() {
        // Arrange
        AttributeTemplateCreateRequestVO sparseAttrVo = new AttributeTemplateCreateRequestVO();
        ProductCreateRequestVO emptyProdVo = new ProductCreateRequestVO();
        ProductCreateRequestVO sparseProdVo = new ProductCreateRequestVO();
        sparseProdVo.setSkus(Collections.singletonList(null));

        CategoryResponse catRespWithNullChildren = new CategoryResponse();
        catRespWithNullChildren.setChildren(null);
        AttributeTemplateResponse attrRespNullOptions = new AttributeTemplateResponse();
        ProductResponse emptyProdResp = new ProductResponse();
        ProductResponse prodRespWithNullElement = new ProductResponse();
        prodRespWithNullElement.setSkus(Collections.singletonList(null));

        ApiResponse<CategoryResponse> nullCatData = ResponseUtil.success(null);
        ApiResponse<List<CategoryResponse>> nullCatList = ResponseUtil.success(null);
        ApiResponse<AttributeTemplateResponse> nullAttrData = ResponseUtil.success(null);
        ApiResponse<List<AttributeTemplateResponse>> nullAttrList = ResponseUtil.success(null);
        ApiResponse<ProductResponse> nullProdData = ResponseUtil.success(null);
        ApiResponse<PageResult<ProductResponse>> nullPageData = ResponseUtil.success(null);
        ApiResponse<PageResult<ProductResponse>> nullPageList = ResponseUtil.success(PageResult.of(null, 0L, 1, 10));
        ApiResponse<SkuResponse> nullSkuData = ResponseUtil.success(null);

        // Act & Assert
        assertNull(CategoryRequestConverter.INSTANCE.toRequest((CategoryCreateRequestVO) null));
        assertNull(CategoryRequestConverter.INSTANCE.toRequest((CategoryUpdateRequestVO) null));
        assertNull(AttributeTemplateRequestConverter.INSTANCE.toRequest(null));
        assertNull(AttributeTemplateRequestConverter.INSTANCE.toRequest(sparseAttrVo).getOptions());
        assertNull(ProductRequestConverter.INSTANCE.toRequest((ProductCreateRequestVO) null));
        assertNull(ProductRequestConverter.INSTANCE.toRequest((StockDeductRequestVO) null));
        assertNull(ProductRequestConverter.INSTANCE.toRequest(emptyProdVo).getSkus());
        assertNull(ProductRequestConverter.INSTANCE.toRequest(sparseProdVo).getAttributes());
        assertNull(ProductRequestConverter.INSTANCE.toRequest(sparseProdVo).getSkus().get(0));

        assertNull(CategoryVOConverter.INSTANCE.toResponse(null));
        assertNull(CategoryVOConverter.INSTANCE.toResponse(nullCatData).getData());
        assertNull(CategoryVOConverter.INSTANCE.toResponse(ResponseUtil.success(catRespWithNullChildren)).getData().getChildren());
        assertNull(CategoryVOConverter.INSTANCE.toListResponse(null));
        assertNull(CategoryVOConverter.INSTANCE.toListResponse(nullCatList).getData());
        assertNull(CategoryVOConverter.INSTANCE.toListResponse(ResponseUtil.success(Collections.singletonList(null))).getData().get(0));

        assertNull(AttributeTemplateVOConverter.INSTANCE.toResponse(null));
        assertNull(AttributeTemplateVOConverter.INSTANCE.toResponse(nullAttrData).getData());
        assertNull(AttributeTemplateVOConverter.INSTANCE.toResponse(ResponseUtil.success(attrRespNullOptions)).getData().getOptions());
        assertNull(AttributeTemplateVOConverter.INSTANCE.toListResponse(null));
        assertNull(AttributeTemplateVOConverter.INSTANCE.toListResponse(nullAttrList).getData());
        assertNull(AttributeTemplateVOConverter.INSTANCE.toListResponse(ResponseUtil.success(Collections.singletonList(null))).getData().get(0));

        assertNull(ProductVOConverter.INSTANCE.toResponse(null));
        assertNull(ProductVOConverter.INSTANCE.toResponse(nullProdData).getData());
        assertNull(ProductVOConverter.INSTANCE.toResponse(ResponseUtil.success(emptyProdResp)).getData().getSkus());
        assertNull(ProductVOConverter.INSTANCE.toResponse(ResponseUtil.success(prodRespWithNullElement)).getData().getAttributes());
        assertNull(ProductVOConverter.INSTANCE.toResponse(ResponseUtil.success(prodRespWithNullElement)).getData().getSkus().get(0));
        assertNull(ProductVOConverter.INSTANCE.toPageResponse(null));
        assertNull(ProductVOConverter.INSTANCE.toPageResponse(nullPageData).getData());
        assertNull(ProductVOConverter.INSTANCE.toPageResponse(nullPageList).getData().getList());
        assertNull(ProductVOConverter.INSTANCE.toSkuResponse(null));
        assertNull(ProductVOConverter.INSTANCE.toSkuResponse(nullSkuData).getData());
    }
}
