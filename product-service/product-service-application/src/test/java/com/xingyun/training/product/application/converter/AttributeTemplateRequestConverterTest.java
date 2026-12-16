package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.application.domain.request.attribute.AttributeTemplateCreateRequestVO;
import com.xingyun.training.product.application.domain.request.attribute.AttributeTemplateListRequestVO;
import com.xingyun.training.product.client.request.AttributeTemplateCreateRequest;
import com.xingyun.training.product.client.request.AttributeTemplateListRequest;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * <p> @description 单元测试：AttributeTemplateRequestConverter。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class AttributeTemplateRequestConverterTest {

    private final AttributeTemplateRequestConverter converter = AttributeTemplateRequestConverter.INSTANCE;

    @Test
    void toRequestShouldMapCreateVO() {
        AttributeTemplateCreateRequestVO vo = new AttributeTemplateCreateRequestVO();
        vo.setName("颜色");
        vo.setOptions(List.of("白", "黑"));
        vo.setSkuDimension(Boolean.TRUE);

        AttributeTemplateCreateRequest request = converter.toRequest(vo);

        assertEquals("颜色", request.getName());
        assertEquals(2, request.getOptions().size());
        assertEquals(Boolean.TRUE, request.getSkuDimension());
    }

    @Test
    void toRequestShouldMapListVO() {
        AttributeTemplateListRequestVO vo = new AttributeTemplateListRequestVO();
        vo.setKeyword("颜");

        AttributeTemplateListRequest request = converter.toRequest(vo);

        assertEquals("颜", request.getKeyword());
    }
}
