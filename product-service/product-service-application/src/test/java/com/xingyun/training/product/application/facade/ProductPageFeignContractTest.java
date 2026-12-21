package com.xingyun.training.product.application.facade;

import com.xingyun.training.product.client.facade.ProductFacade;
import com.xingyun.training.product.client.request.ProductPageRequest;
import feign.Feign;
import feign.Request;
import feign.Response;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.openfeign.support.SpringMvcContract;
import org.springframework.web.util.UriComponentsBuilder;
import org.springframework.web.util.UriUtils;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/** 实际运行 Feign 契约和请求构造；仅在发送边界捕获请求，不访问外部服务。 */
class ProductPageFeignContractTest {
    /** 防止 GET Request 对象误编码成请求体，或遗漏新加入的 categoryId。 */
    @Test
    void encodesAllFiveFieldsAsGetQueryAndOmitsNullFilters() {
        AtomicReference<Request> sent = new AtomicReference<>();
        ProductFacade client = Feign.builder().contract(new SpringMvcContract())
                .client((request, options) -> {
                    sent.set(request);
                    // 204 不需要业务解码，本测试只验证真实生成的出站请求。
                    return Response.builder().request(request).status(204).reason("No Content").build();
                }).target(ProductFacade.class, "http://product.test");
        ProductPageRequest input = new ProductPageRequest();
        input.setPage(2);
        input.setSize(100);
        input.setKeyword("纯棉 上衣");
        input.setStatus("OFF");
        input.setCategoryId(Long.MAX_VALUE);
        client.page(input);
        assertEquals(Request.HttpMethod.GET, sent.get().httpMethod());
        assertEquals("/api/products/page", URI.create(sent.get().url()).getPath());
        assertNull(sent.get().body());
        var query = UriComponentsBuilder.fromUriString(sent.get().url()).build().getQueryParams();
        assertEquals(5, query.size());
        assertEquals("2", query.getFirst("page"));
        assertEquals("100", query.getFirst("size"));
        assertEquals("OFF", query.getFirst("status"));
        assertEquals(Long.toString(Long.MAX_VALUE), query.getFirst("categoryId"));
        assertEquals("纯棉 上衣", UriUtils.decode(query.getFirst("keyword"), StandardCharsets.UTF_8));
        client.page(new ProductPageRequest());
        var defaults = UriComponentsBuilder.fromUriString(sent.get().url()).build().getQueryParams();
        assertEquals(2, defaults.size());
        assertEquals("1", defaults.getFirst("page"));
        assertEquals("10", defaults.getFirst("size"));
    }
}
