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
 * <p> @description 集成测试：AccountPageIntegrationTest，验证账号分页接口的筛选与手机号脱敏，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-12-19
 **/
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AccountPageIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void shouldPageAccountsByKeywordAndStatusWithMaskedPhone() throws Exception {
        // Arrange - 注册买家并登录，拿到访问受保护接口的 token
        long nano = Math.abs(System.nanoTime());
        String keyword = "page" + nano;
        String suffix = String.format("%08d", nano % 100_000_000);
        String buyerAccount = "buyer" + nano;
        String buyerPhone = "138" + suffix;
        Map<String, Object> register = Map.of(
                "account", buyerAccount,
                "password", "123456",
                "name", keyword + "买家",
                "phone", buyerPhone
        );
        ResponseEntity<String> registerResponse = restTemplate.postForEntity(
                url("/api/buyers/register"), register, String.class);
        assertEquals(200, registerResponse.getStatusCode().value());
        JsonNode registerBody = objectMapper.readTree(registerResponse.getBody());
        assertEquals(0, registerBody.path("code").asInt());
        long buyerAccountId = registerBody.path("data").path("accountId").asLong();

        ResponseEntity<String> loginResponse = restTemplate.postForEntity(
                url("/api/accounts/login"),
                Map.of("account", buyerAccount, "password", "123456"),
                String.class);
        assertEquals(200, loginResponse.getStatusCode().value());
        JsonNode loginBody = objectMapper.readTree(loginResponse.getBody());
        assertEquals(0, loginBody.path("code").asInt());
        String token = loginBody.path("data").path("token").asText();
        assertFalse(token.isBlank());

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.setContentType(MediaType.APPLICATION_JSON);

        // Arrange - 再创建一个同关键字的卖家账号，使分页能命中两条
        String sellerAccount = "seller" + nano;
        String sellerPhone = "139" + suffix;
        Map<String, Object> createAccount = Map.of(
                "account", sellerAccount,
                "password", "654321",
                "name", keyword + "卖家",
                "phone", sellerPhone,
                "role", "SELLER"
        );
        ResponseEntity<String> createResponse = restTemplate.postForEntity(
                url("/api/accounts/create"), new HttpEntity<>(createAccount, headers), String.class);
        assertEquals(200, createResponse.getStatusCode().value());
        JsonNode createBody = objectMapper.readTree(createResponse.getBody());
        assertEquals(0, createBody.path("code").asInt());
        long sellerAccountId = createBody.path("data").path("accountId").asLong();

        // Act - 按关键字 + 启用状态分页查询
        ResponseEntity<String> pageResponse = restTemplate.exchange(
                url("/api/accounts/page?page=1&size=10&keyword=" + keyword + "&status=1"),
                HttpMethod.GET, new HttpEntity<>(headers), String.class);

        // Assert - 分页元数据、两条账号及手机号脱敏
        assertEquals(200, pageResponse.getStatusCode().value());
        JsonNode pageBody = objectMapper.readTree(pageResponse.getBody());
        assertEquals(0, pageBody.path("code").asInt());
        JsonNode pageData = pageBody.path("data");
        assertEquals(2, pageData.path("total").asLong());
        assertEquals(1, pageData.path("page").asInt());
        assertEquals(10, pageData.path("size").asInt());
        assertEquals(2, pageData.path("list").size());

        boolean buyerFound = false;
        boolean sellerFound = false;
        for (JsonNode item : pageData.path("list")) {
            long accountId = item.path("accountId").asLong();
            if (accountId == buyerAccountId) {
                buyerFound = true;
                assertEquals(buyerAccount, item.path("account").asText());
                assertEquals(keyword + "买家", item.path("name").asText());
                assertEquals(MaskUtil.maskPhone(buyerPhone), item.path("phone").asText());
                assertEquals(1, item.path("status").asInt());
                assertEquals("BUYER", item.path("role").asText());
            }
            if (accountId == sellerAccountId) {
                sellerFound = true;
                assertEquals(sellerAccount, item.path("account").asText());
                assertEquals(keyword + "卖家", item.path("name").asText());
                assertEquals(MaskUtil.maskPhone(sellerPhone), item.path("phone").asText());
                assertEquals(1, item.path("status").asInt());
                assertEquals("SELLER", item.path("role").asText());
            }
        }
        assertTrue(buyerFound);
        assertTrue(sellerFound);

        // Act - 按关键字 + 禁用状态查询，验证 status 精确过滤
        ResponseEntity<String> disabledResponse = restTemplate.exchange(
                url("/api/accounts/page?page=1&size=10&keyword=" + keyword + "&status=0"),
                HttpMethod.GET, new HttpEntity<>(headers), String.class);

        // Assert - 两条账号均为启用状态，禁用筛选应返回空页
        assertEquals(200, disabledResponse.getStatusCode().value());
        JsonNode disabledBody = objectMapper.readTree(disabledResponse.getBody());
        assertEquals(0, disabledBody.path("code").asInt());
        JsonNode disabledData = disabledBody.path("data");
        assertEquals(0, disabledData.path("total").asLong());
        assertEquals(0, disabledData.path("list").size());
    }

    private String url(String path) {
        return "http://localhost:" + port + path;
    }
}
