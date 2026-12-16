package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.application.domain.response.attribute.AttributeTemplateResponseVO;
import com.xingyun.training.product.client.response.AttributeTemplateResponse;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * <p> @description 单元测试：AttributeTemplateVOConverter。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class AttributeTemplateVOConverterTest {

    @Test
    void toVOShouldMapFields() {
        AttributeTemplateResponse response = new AttributeTemplateResponse();
        response.setId(7L);
        response.setName("颜色");
        response.setOptions(List.of("白"));
        response.setSkuDimension(Boolean.TRUE);

        AttributeTemplateResponseVO vo = AttributeTemplateVOConverter.INSTANCE.toVO(response);

        assertEquals(7L, vo.getId());
        assertEquals("颜色", vo.getName());
        assertEquals(1, vo.getOptions().size());
        assertEquals(Boolean.TRUE, vo.getSkuDimension());
    }
}
