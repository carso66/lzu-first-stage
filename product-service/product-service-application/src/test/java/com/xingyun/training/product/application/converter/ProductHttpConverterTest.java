package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.application.domain.request.product.ProductCreateRequestVO;
import com.xingyun.training.product.application.domain.request.product.SkuRequestVO;
import com.xingyun.training.product.application.domain.response.product.ProductResponseVO;
import com.xingyun.training.product.client.request.ProductCreateRequest;
import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.common.domain.dto.SkuDTO;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** 执行真实编译生成的 MapStruct，验证字段、默认值边界及跨层可变对象隔离。 */
class ProductHttpConverterTest {
    /** HTTP 输入保留原始名称、精确整数和未传状态，不提前执行领域规则。 */
    @Test
    void copiesAllRequestFieldsWithoutNormalizingOrSharingReferences() {
        ProductCreateRequestVO vo = request();
        ProductCreateRequest result = ProductRequestConverter.INSTANCE.toRequest(vo);
        assertEquals(" 商品 ", result.getName());
        assertEquals(10L, result.getCategoryId());
        assertEquals(vo.getAttributes(), result.getAttributes());
        assertNotSame(vo.getAttributes(), result.getAttributes());
        assertNotSame(vo.getSkus(), result.getSkus());
        assertEquals(2, result.getSkus().size());
        assertEquals(" 红/M ", result.getSkus().getFirst().getSpec());
        assertEquals(Long.MAX_VALUE, result.getSkus().getFirst().getPrice());
        assertEquals(Integer.MAX_VALUE, result.getSkus().getFirst().getStock());
        assertNull(result.getSkus().getFirst().getStatus());
        assertEquals(0, result.getSkus().get(1).getStatus());
        // 修改来源的集合及嵌套对象，目标数据不受影响。
        vo.getAttributes().put("颜色", "蓝");
        vo.getSkus().getFirst().setPrice(1L);
        vo.getSkus().clear();
        assertEquals("红", result.getAttributes().get("颜色"));
        assertEquals(Long.MAX_VALUE, result.getSkus().getFirst().getPrice());
        assertEquals(2, result.getSkus().size());
    }

    /** 保留 null 给既有验证/领域逻辑，不由转换器捏造空规格或默认状态。 */
    @Test
    void preservesNullRequestAndOptionalFields() {
        assertNull(ProductRequestConverter.INSTANCE.toRequest(null));
        assertNull(ProductRequestConverter.INSTANCE.toSkuRequest(null));
        ProductCreateRequest result = ProductRequestConverter.INSTANCE.toRequest(new ProductCreateRequestVO());
        assertNull(result.getName());
        assertNull(result.getCategoryId());
        assertNull(result.getAttributes());
        assertNull(result.getSkus());
    }

    /** 空集合仍为空；null 规格成员不静默丢弃，由入口的元素约束拒绝。 */
    @Test
    void preservesEmptyCollectionsAndNullSkuElement() {
        ProductCreateRequestVO vo = new ProductCreateRequestVO();
        vo.setAttributes(Map.of());
        vo.setSkus(List.of());
        ProductCreateRequest result = ProductRequestConverter.INSTANCE.toRequest(vo);
        assertTrue(result.getAttributes().isEmpty());
        assertTrue(result.getSkus().isEmpty());
        vo.setSkus(java.util.Arrays.asList((SkuRequestVO) null));
        assertNull(ProductRequestConverter.INSTANCE.toRequest(vo).getSkus().getFirst());
    }

    /** 响应全部六个顶层/嵌套字段完整转换，保留禁用与零价零库存规格。 */
    @Test
    void copiesCompleteResponseAndIsolatesNestedObjects() {
        ProductResponse response = response();
        ProductResponseVO result = ProductVOConverter.INSTANCE.toVO(response);
        assertEquals(20L, result.getId());
        assertEquals("商品", result.getName());
        assertEquals(10L, result.getCategoryId());
        assertEquals("OFF", result.getStatus());
        assertEquals(response.getAttributes(), result.getAttributes());
        assertNotSame(response.getAttributes(), result.getAttributes());
        assertNotSame(response.getSkus(), result.getSkus());
        var sku = result.getSkus().getFirst();
        assertEquals(30L, sku.getId());
        assertEquals(20L, sku.getProductId());
        assertEquals(" 红/M ", sku.getSpec());
        assertEquals(0L, sku.getPrice());
        assertEquals(0, sku.getStock());
        assertEquals(0, sku.getStatus());
        response.getAttributes().clear();
        response.getSkus().getFirst().setStock(9);
        response.getSkus().clear();
        assertEquals("红", result.getAttributes().get("颜色"));
        assertEquals(0, sku.getStock());
        assertEquals(1, result.getSkus().size());
    }

    /** null 和空集合按输入语义转换，不把合法空结果变成 null。 */
    @Test
    void preservesNullAndEmptyResponseShapes() {
        assertNull(ProductVOConverter.INSTANCE.toVO(null));
        assertNull(ProductVOConverter.INSTANCE.toSkuVO(null));
        ProductResponse response = new ProductResponse();
        assertNull(ProductVOConverter.INSTANCE.toVO(response).getSkus());
        response.setAttributes(Map.of());
        response.setSkus(List.of());
        ProductResponseVO result = ProductVOConverter.INSTANCE.toVO(response);
        assertTrue(result.getAttributes().isEmpty());
        assertTrue(result.getSkus().isEmpty());
    }

    /** 构造可变集合，确保隔离断言确实能检测浅拷贝错误。 */
    private ProductCreateRequestVO request() {
        ProductCreateRequestVO vo = new ProductCreateRequestVO();
        vo.setName(" 商品 ");
        vo.setCategoryId(10L);
        vo.setAttributes(new LinkedHashMap<>(Map.of("颜色", "红")));
        SkuRequestVO enabled = new SkuRequestVO();
        enabled.setSpec(" 红/M ");
        enabled.setPrice(Long.MAX_VALUE);
        enabled.setStock(Integer.MAX_VALUE);
        SkuRequestVO disabled = new SkuRequestVO();
        disabled.setStatus(0);
        vo.setSkus(new ArrayList<>(List.of(enabled, disabled)));
        return vo;
    }

    /** 禁用规格必须完整保留，不能在输出转换器里当作无效数据过滤。 */
    private ProductResponse response() {
        ProductResponse response = new ProductResponse();
        response.setId(20L);
        response.setName("商品");
        response.setCategoryId(10L);
        response.setStatus("OFF");
        response.setAttributes(new LinkedHashMap<>(Map.of("颜色", "红")));
        SkuDTO sku = new SkuDTO();
        sku.setId(30L);
        sku.setProductId(20L);
        sku.setSpec(" 红/M ");
        sku.setPrice(0L);
        sku.setStock(0);
        sku.setStatus(0);
        response.setSkus(new ArrayList<>(List.of(sku)));
        return response;
    }
}
