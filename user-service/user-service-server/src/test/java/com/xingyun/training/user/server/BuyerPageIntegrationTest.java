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
 * <p> @description 集成测试：BuyerPageIntegrationTest，验证买家分页接口的关键字匹配、状态过滤、分页元数据与手机号脱敏，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-12-20
 **/
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class BuyerPageIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void shouldPageBuyersByKeywordAndStatusWithMaskedPhone() throws Exception {
        // Arrange - 注册两个同关键字的买家，并登录第一个买家拿 token
        long nano = Math.abs(System.nanoTime());
        String keyword = "buyerPage" + nano;
        String suffix = String.format("%08d", nano % 100_000_000);
        String firstAccount = "buyerPageA" + nano;
        String secondAccount = "buyerPageB" + nano;
        String firstPhone = "137" + suffix;
        String secondPhone = "136" + suffix;

        JsonNode firstBuyer = register(firstAccount, keyword + "甲", firstPhone);
        long firstBuyerId = firstBuyer.path("buyerId").asLong();
        long firstAccountId = firstBuyer.path("accountId").asLong();
        JsonNode secondBuyer = register(secondAccount, keyword + "乙", secondPhone);
        long secondBuyerId = secondBuyer.path("buyerId").asLong();
        long secondAccountId = secondBuyer.path("accountId").asLong();
        assertTrue(firstBuyerId > 0);
        assertTrue(secondBuyerId > 0);

        String token = login(firstAccount);
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.setContentType(MediaType.APPLICATION_JSON);

        // Act - 按关键字 + 启用状态分页查询
        ResponseEntity<String> pageResponse = restTemplate.exchange(
                url("/api/buyers/page?page=1&size=10&keyword=" + keyword + "&status=1"),
                HttpMethod.GET, new HttpEntity<>(headers), String.class);

        // Assert - 分页元数据、两条买家及手机号脱敏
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
            long buyerId = item.path("buyerId").asLong();
            if (buyerId == firstBuyerId) {
                firstFound = true;
                assertEquals(firstAccountId, item.path("accountId").asLong());
                assertEquals(keyword + "甲", item.path("name").asText());
                assertEquals(MaskUtil.maskPhone(firstPhone), item.path("phone").asText());
                assertEquals(1, item.path("status").asInt());
                assertEquals(1, item.path("cooperationStatus").asInt());
            }
            if (buyerId == secondBuyerId) {
                secondFound = true;
                assertEquals(secondAccountId, item.path("accountId").asLong());
                assertEquals(keyword + "乙", item.path("name").asText());
                assertEquals(MaskUtil.maskPhone(secondPhone), item.path("phone").asText());
                assertEquals(1, item.path("status").asInt());
                assertEquals(1, item.path("cooperationStatus").asInt());
            }
        }
        assertTrue(firstFound);
        assertTrue(secondFound);

        // Act - 按关键字 + 禁用状态查询，验证 status 精确过滤
        ResponseEntity<String> disabledResponse = restTemplate.exchange(
                url("/api/buyers/page?page=1&size=10&keyword=" + keyword + "&status=0"),
                HttpMethod.GET, new HttpEntity<>(headers), String.class);

        // Assert - 两条买家均为启用状态，禁用筛选应返回空页
        assertEquals(200, disabledResponse.getStatusCode().value());
        JsonNode disabledBody = objectMapper.readTree(disabledResponse.getBody());
        assertEquals(0, disabledBody.path("code").asInt());
        JsonNode disabledData = disabledBody.path("data");
        assertEquals(0, disabledData.path("total").asLong());
        assertEquals(0, disabledData.path("list").size());

        // Act - 用手机号作为关键字查询，验证 keyword 同时匹配 name / phone
        ResponseEntity<String> phoneResponse = restTemplate.exchange(
                url("/api/buyers/page?page=1&size=10&keyword=" + firstPhone),
                HttpMethod.GET, new HttpEntity<>(headers), String.class);

        // Assert - 只命中第一个买家
        assertEquals(200, phoneResponse.getStatusCode().value());
        JsonNode phoneBody = objectMapper.readTree(phoneResponse.getBody());
        assertEquals(0, phoneBody.path("code").asInt());
        JsonNode phoneData = phoneBody.path("data");
        assertEquals(1, phoneData.path("total").asLong());
        assertEquals(1, phoneData.path("list").size());
        assertEquals(firstBuyerId, phoneData.path("list").get(0).path("buyerId").asLong());

        // Act - 第二页每页 1 条，验证 page / size 参数与 id 倒序
        ResponseEntity<String> secondPageResponse = restTemplate.exchange(
                url("/api/buyers/page?page=2&size=1&keyword=" + keyword),
                HttpMethod.GET, new HttpEntity<>(headers), String.class);

        // Assert - id 倒序后第二页是第一个买家
        assertEquals(200, secondPageResponse.getStatusCode().value());
        JsonNode secondPageBody = objectMapper.readTree(secondPageResponse.getBody());
        assertEquals(0, secondPageBody.path("code").asInt());
        JsonNode secondPageData = secondPageBody.path("data");
        assertEquals(2, secondPageData.path("total").asLong());
        assertEquals(2, secondPageData.path("page").asInt());
        assertEquals(1, secondPageData.path("size").asInt());
        assertEquals(1, secondPageData.path("list").size());
        assertEquals(firstBuyerId, secondPageData.path("list").get(0).path("buyerId").asLong());
    }

    /**
     * 注册买家并校验注册成功，返回 data 节点。
     */
    private JsonNode register(String account, String name, String phone) throws Exception {
        ResponseEntity<String> response = restTemplate.postForEntity(
                url("/api/buyers/register"),
                Map.of("account", account, "password", "123456", "name", name, "phone", phone),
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
