package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.application.domain.request.product.ProductCreateRequestVO;
import com.xingyun.training.product.application.domain.request.product.ProductIdRequestVO;
import com.xingyun.training.product.application.domain.request.product.ProductPageRequestVO;
import com.xingyun.training.product.application.domain.request.product.SkuDetailRequestVO;
import com.xingyun.training.product.application.domain.request.product.SkuRequestVO;
import com.xingyun.training.product.application.domain.request.product.StockDeductRequestVO;
import com.xingyun.training.product.client.request.ProductCreateRequest;
import com.xingyun.training.product.client.request.ProductIdRequest;
import com.xingyun.training.product.client.request.ProductPageRequest;
import com.xingyun.training.product.client.request.SkuDetailRequest;
import com.xingyun.training.product.client.request.StockDeductRequest;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * <p> @description 单元测试：ProductRequestConverter（RequestVO -> client Request）。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class ProductRequestConverterTest {

    private final ProductRequestConverter converter = ProductRequestConverter.INSTANCE;

    @Test
    void toRequestShouldMapCreateVOWithSkus() {
        SkuRequestVO sku = new SkuRequestVO();
        sku.setSpec("颜色:白");
        sku.setPrice(9900L);
        sku.setStock(3);
        ProductCreateRequestVO vo = new ProductCreateRequestVO();
        vo.setName("连衣裙");
        vo.setCategoryId(2L);
        vo.setAttributes(Map.of("颜色", "白"));
        vo.setSkus(List.of(sku));

        ProductCreateRequest request = converter.toRequest(vo);

        assertEquals("连衣裙", request.getName());
        assertEquals(2L, request.getCategoryId());
        assertEquals("白", request.getAttributes().get("颜色"));
        assertEquals(1, request.getSkus().size());
        assertEquals(9900L, request.getSkus().get(0).getPrice());
        assertEquals(3, request.getSkus().get(0).getStock());
    }

    @Test
    void toRequestShouldMapIdAndPageVO() {
        ProductIdRequestVO idVO = new ProductIdRequestVO();
        idVO.setId(5L);
        ProductIdRequest idRequest = converter.toRequest(idVO);

        ProductPageRequestVO pageVO = new ProductPageRequestVO();
        pageVO.setPage(2);
        pageVO.setSize(20);
        pageVO.setKeyword("裙");
        pageVO.setStatus("ON");
        pageVO.setCategoryId(2L);
        ProductPageRequest pageRequest = converter.toRequest(pageVO);

        assertEquals(5L, idRequest.getId());
        assertEquals(2, pageRequest.getPage());
        assertEquals(20, pageRequest.getSize());
        assertEquals("裙", pageRequest.getKeyword());
        assertEquals("ON", pageRequest.getStatus());
        assertEquals(2L, pageRequest.getCategoryId());
    }

    @Test
    void toRequestShouldMapInternalVOs() {
        SkuDetailRequestVO detailVO = new SkuDetailRequestVO();
        detailVO.setSkuId(50L);
        StockDeductRequestVO deductVO = new StockDeductRequestVO();
        deductVO.setSkuId(50L);
        deductVO.setQuantity(3);

        SkuDetailRequest detailRequest = converter.toRequest(detailVO);
        StockDeductRequest deductRequest = converter.toRequest(deductVO);

        assertEquals(50L, detailRequest.getSkuId());
        assertEquals(50L, deductRequest.getSkuId());
        assertEquals(3, deductRequest.getQuantity());
    }
}
