package com.xingyun.training.user.server;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xingyun.training.user.common.util.MaskUtil;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * <p> @description 集成测试：SellerPageIntegrationTest，验证卖家分页接口的关键字匹配（姓名/手机号/店铺名）、状态过滤、分页元数据与手机号脱敏，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-12-22
 **/
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class SellerPageIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void shouldPageSellersByKeywordAndStatusWithMaskedPhone() throws Exception {
        // Arrange - 注册两个卖家：第一个通过姓名命中关键字，第二个通过店铺名命中关键字
        long nano = Math.abs(System.nanoTime());
        String keyword = "sellerPage" + nano;
        String suffix = String.format("%08d", nano % 100_000_000);
        String firstAccount = "sellerPageA" + nano;
        String secondAccount = "sellerPageB" + nano;
        String firstPhone = "133" + suffix;
        String secondPhone = "132" + suffix;
        String firstShopName = "店铺甲" + nano;
        String secondShopName = keyword + "店";

        JsonNode firstSeller = register(firstAccount, keyword + "甲", firstPhone, firstShopName);
        long firstSellerId = firstSeller.path("sellerId").asLong();
        long firstAccountId = firstSeller.path("accountId").asLong();
        JsonNode secondSeller = register(secondAccount, "卖家乙" + nano, secondPhone, secondShopName);
        long secondSellerId = secondSeller.path("sellerId").asLong();
        long secondAccountId = secondSeller.path("accountId").asLong();
        assertTrue(firstSellerId > 0);
        assertTrue(secondSellerId > 0);

        String token = login(firstAccount);
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.setContentType(MediaType.APPLICATION_JSON);

        // Act - 按关键字 + 启用状态分页查询
        ResponseEntity<String> pageResponse = restTemplate.exchange(
                url("/api/sellers/page?page=1&size=10&keyword=" + keyword + "&status=1"),
                HttpMethod.GET, new HttpEntity<>(headers), String.class);

        // Assert - 分页元数据、两条卖家及手机号脱敏
        assertEquals(200, pageResponse.getStatusCode().value());
        JsonNode pageBody = objectMapper.readTree(pageResponse.getBody());
        assertEquals(0, pageBody.path("code").asInt());
        JsonNode pageData = pageBody.path("data");
        assertEquals(2, pageData.path("total").asLong());
        assertEquals(1, pageData.path("page").asInt());
        assertEquals(10, pageData.path("size").asInt());
        assertEquals(2, pageData.path("list").size());

        boolean firstFound = false;
        boolean secondFound = false;
        for (JsonNode item : pageData.path("list")) {
            long sellerId = item.path("sellerId").asLong();
            if (sellerId == firstSellerId) {
                firstFound = true;
                assertEquals(firstAccountId, item.path("accountId").asLong());
                assertEquals(keyword + "甲", item.path("name").asText());
                assertEquals(MaskUtil.maskPhone(firstPhone), item.path("phone").asText());
                assertEquals(firstShopName, item.path("shopName").asText());
                assertEquals(1, item.path("status").asInt());
            }
            if (sellerId == secondSellerId) {
                secondFound = true;
                assertEquals(secondAccountId, item.path("accountId").asLong());
                assertEquals("卖家乙" + nano, item.path("name").asText());
                assertEquals(MaskUtil.maskPhone(secondPhone), item.path("phone").asText());
                assertEquals(secondShopName, item.path("shopName").asText());
                assertEquals(1, item.path("status").asInt());
            }
        }
        assertTrue(firstFound);
        assertTrue(secondFound);

        // Act - 按关键字 + 禁用状态查询，验证 status 精确过滤
        ResponseEntity<String> disabledResponse = restTemplate.exchange(
                url("/api/sellers/page?page=1&size=10&keyword=" + keyword + "&status=0"),
                HttpMethod.GET, new HttpEntity<>(headers), String.class);

        // Assert - 两条卖家均为启用状态，禁用筛选应返回空页
        assertEquals(200, disabledResponse.getStatusCode().value());
        JsonNode disabledBody = objectMapper.readTree(disabledResponse.getBody());
        assertEquals(0, disabledBody.path("code").asInt());
        JsonNode disabledData = disabledBody.path("data");
        assertEquals(0, disabledData.path("total").asLong());
        assertEquals(0, disabledData.path("list").size());

        // Act - 用手机号作为关键字查询，验证 keyword 同时匹配 phone
        ResponseEntity<String> phoneResponse = restTemplate.exchange(
                url("/api/sellers/page?page=1&size=10&keyword=" + firstPhone),
                HttpMethod.GET, new HttpEntity<>(headers), String.class);

        // Assert - 只命中第一个卖家
        assertEquals(200, phoneResponse.getStatusCode().value());
        JsonNode phoneBody = objectMapper.readTree(phoneResponse.getBody());
        assertEquals(0, phoneBody.path("code").asInt());
        JsonNode phoneData = phoneBody.path("data");
        assertEquals(1, phoneData.path("total").asLong());
        assertEquals(1, phoneData.path("list").size());
        assertEquals(firstSellerId, phoneData.path("list").get(0).path("sellerId").asLong());

        // Act - 第二页每页 1 条，验证 page / size 参数与 id 倒序
        ResponseEntity<String> secondPageResponse = restTemplate.exchange(
                url("/api/sellers/page?page=2&size=1&keyword=" + keyword),
                HttpMethod.GET, new HttpEntity<>(headers), String.class);

        // Assert - id 倒序后第二页是第一个卖家
        assertEquals(200, secondPageResponse.getStatusCode().value());
        JsonNode secondPageBody = objectMapper.readTree(secondPageResponse.getBody());
        assertEquals(0, secondPageBody.path("code").asInt());
        JsonNode secondPageData = secondPageBody.path("data");
        assertEquals(2, secondPageData.path("total").asLong());
        assertEquals(2, secondPageData.path("page").asInt());
        assertEquals(1, secondPageData.path("size").asInt());
        assertEquals(1, secondPageData.path("list").size());
        assertEquals(firstSellerId, secondPageData.path("list").get(0).path("sellerId").asLong());
    }

    /**
     * 注册卖家并校验注册成功，返回 data 节点。
     */
    private JsonNode register(String account, String name, String phone, String shopName) throws Exception {
        ResponseEntity<String> response = restTemplate.postForEntity(
                url("/api/sellers/register"),
                Map.of("account", account, "password", "123456",
                        "name", name, "phone", phone, "shopName", shopName),
                String.class);
        assertEquals(200, response.getStatusCode().value());
        JsonNode body = objectMapper.readTree(response.getBody());
        assertEquals(0, body.path("code").asInt());
        return body.path("data");
    }

    /**
     * 登录并返回 token。
     */
    private String login(String account) throws Exception {
        ResponseEntity<String> response = restTemplate.postForEntity(
                url("/api/accounts/login"),
                Map.of("account", account, "password", "123456"),
                String.class);
        assertEquals(200, response.getStatusCode().value());
        JsonNode body = objectMapper.readTree(response.getBody());
        assertEquals(0, body.path("code").asInt());
        String token = body.path("data").path("token").asText();
        assertFalse(token.isBlank());
        return token;
    }

    private String url(String path) {
        return "http://localhost:" + port + path;
    }
}
