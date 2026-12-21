package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.application.domain.request.attribute.AttributeTemplateCreateRequestVO;
import com.xingyun.training.product.application.domain.response.attribute.AttributeTemplateResponseVO;
import com.xingyun.training.product.client.request.AttributeTemplateCreateRequest;
import com.xingyun.training.product.client.response.AttributeTemplateResponse;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** 真实运行两个 HTTP MapStruct 转换器，验证字段、null 语义与集合隔离。 */
class AttributeTemplateHttpConverterTest {
    /** 创建转换保留原名称和显式 false，不在入口偷偷填充或规范化。 */
    @Test
    void copiesAllRequestFieldsWithoutSharingOptions() {
        AttributeTemplateCreateRequestVO vo = new AttributeTemplateCreateRequestVO();
        vo.setCategoryId(10L);
        vo.setName(" 颜色 ");
        vo.setOptions(new ArrayList<>(Arrays.asList("中文", "a\"b", "", "  ", null, "中文")));
        vo.setSkuDimension(true);
        vo.setRequired(false);

        AttributeTemplateCreateRequest request = AttributeTemplateRequestConverter.INSTANCE.toRequest(vo);

        assertEquals(10L, request.getCategoryId());
        assertEquals(" 颜色 ", request.getName());
        assertTrue(request.getSkuDimension());
        assertFalse(request.getRequired());
        assertEquals(vo.getOptions(), request.getOptions());
        assertNotSame(vo.getOptions(), request.getOptions());
        request.getOptions().add("只修改请求副本");
        assertEquals(6, vo.getOptions().size());
    }

    /** 字段 null 原样保留，默认值由已审阅的领域服务确定。 */
    @Test
    void preservesMissingRequestFields() {
        AttributeTemplateCreateRequest request = AttributeTemplateRequestConverter.INSTANCE
                .toRequest(new AttributeTemplateCreateRequestVO());
        assertNotNull(request);
        assertNull(request.getCategoryId());
        assertNull(request.getName());
        assertNull(request.getOptions());
        assertNull(request.getSkuDimension());
        assertNull(request.getRequired());
    }

    /** 空源不虚构请求对象。 */
    @Test
    void returnsNullForNullRequest() {
        assertNull(AttributeTemplateRequestConverter.INSTANCE.toRequest(null));
    }

    /** 六个响应字段完整映射，HTTP VO 的集合修改不能污染客户端 Response。 */
    @Test
    void copiesAllResponseFieldsWithoutSharingOptions() {
        AttributeTemplateResponse response = response(20L);
        response.setOptions(new ArrayList<>(Arrays.asList("红", null, "")));

        AttributeTemplateResponseVO vo = AttributeTemplateVOConverter.INSTANCE.toVO(response);

        assertEquals(20L, vo.getId());
        assertEquals(10L, vo.getCategoryId());
        assertEquals("颜色", vo.getName());
        assertEquals(response.getOptions(), vo.getOptions());
        assertFalse(vo.getSkuDimension());
        assertTrue(vo.getRequired());
        assertNotSame(response.getOptions(), vo.getOptions());
        vo.getOptions().add("仅HTTP响应增加");
        assertEquals(3, response.getOptions().size());
    }

    /** MapStruct 保留 null 源分支；空列表不变成 null，集合转换不改变输入顺序。 */
    @Test
    void handlesNullEmptyAndOrderedResponseLists() {
        AttributeTemplateVOConverter converter = AttributeTemplateVOConverter.INSTANCE;
        assertNull(converter.toVO(null));
        assertNull(converter.toVOList(null));
        assertNotNull(converter.toVOList(List.of()));
        assertTrue(converter.toVOList(List.of()).isEmpty());
        List<AttributeTemplateResponseVO> result = converter.toVOList(List.of(response(30L), response(20L)));
        assertEquals(List.of(30L, 20L), result.stream().map(AttributeTemplateResponseVO::getId).toList());
        assertTrue(result.getFirst().getOptions().isEmpty());
    }

    /** 响应转换不替代领域默认值或数据库 NULL 兼容处理。 */
    @Test
    void preservesNullResponseFields() {
        AttributeTemplateResponseVO vo = AttributeTemplateVOConverter.INSTANCE.toVO(new AttributeTemplateResponse());
        assertNull(vo.getId());
        assertNull(vo.getCategoryId());
        assertNull(vo.getName());
        assertNull(vo.getOptions());
        assertNull(vo.getSkuDimension());
        assertNull(vo.getRequired());
    }

    /** 构造字段完整、可复用但不共享 options 的客户端响应。 */
    private AttributeTemplateResponse response(Long id) {
        AttributeTemplateResponse response = new AttributeTemplateResponse();
        response.setId(id);
        response.setCategoryId(10L);
        response.setName("颜色");
        response.setOptions(new ArrayList<>());
        response.setSkuDimension(false);
        response.setRequired(true);
        return response;
    }
}
