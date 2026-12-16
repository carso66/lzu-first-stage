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
 * <p> @description 集成测试：BuyerRegisterIntegrationTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class BuyerRegisterIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void registerLoginAndQueryDetail() throws Exception {
        // Arrange
        long nano = System.nanoTime();
        String account = "buyer" + nano;
        String phone = "138" + String.format("%08d", Math.abs(nano % 100_000_000));
        String expectedMaskedPhone = MaskUtil.maskPhone(phone);

        Map<String, Object> register = Map.of(
                "account", account,
                "password", "123456",
                "name", "张三",
                "phone", phone
        );

        // Act - 1: 注册买家并获取 buyerId / accountId
        ResponseEntity<String> registerResponse = restTemplate.postForEntity(
                url("/api/buyers/register"), register, String.class);

        // Assert - 1
        assertEquals(200, registerResponse.getStatusCode().value());
        JsonNode registerBody = objectMapper.readTree(registerResponse.getBody());
        assertEquals(0, registerBody.path("code").asInt());
        long buyerId = registerBody.path("data").path("buyerId").asLong();
        long accountId = registerBody.path("data").path("accountId").asLong();
        assertTrue(buyerId > 0);
        assertTrue(accountId > 0);
        assertEquals(expectedMaskedPhone, registerBody.path("data").path("phone").asText());

        // Act - 2: 登录获取 Token 并分别查询买家详情与账号详情
        Map<String, Object> login = Map.of("account", account, "password", "123456");
        ResponseEntity<String> loginResponse = restTemplate.postForEntity(
                url("/api/accounts/login"), login, String.class);
        assertEquals(200, loginResponse.getStatusCode().value());

        JsonNode loginBody = objectMapper.readTree(loginResponse.getBody());
        assertEquals(0, loginBody.path("code").asInt());
        String token = loginBody.path("data").path("token").asText();
        assertFalse(token.isBlank());
        assertEquals(accountId, loginBody.path("data").path("accountId").asLong());
        assertEquals(buyerId, loginBody.path("data").path("identityId").asLong());

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Void> authEntity = new HttpEntity<>(headers);

        ResponseEntity<String> buyerDetailResponse = restTemplate.exchange(
                url("/api/buyers/" + buyerId), HttpMethod.GET, authEntity, String.class);
        ResponseEntity<String> accountDetailResponse = restTemplate.exchange(
                url("/api/accounts/" + accountId), HttpMethod.GET, authEntity, String.class);

        // Assert - 2: 验证买家详情与账号详情及手机号脱敏
        assertEquals(200, buyerDetailResponse.getStatusCode().value());
        JsonNode buyerDetailBody = objectMapper.readTree(buyerDetailResponse.getBody());
        assertEquals(0, buyerDetailBody.path("code").asInt());
        assertEquals(buyerId, buyerDetailBody.path("data").path("buyerId").asLong());
        assertEquals(accountId, buyerDetailBody.path("data").path("accountId").asLong());
        assertEquals("张三", buyerDetailBody.path("data").path("name").asText());
        assertEquals(expectedMaskedPhone, buyerDetailBody.path("data").path("phone").asText());

        assertEquals(200, accountDetailResponse.getStatusCode().value());
        JsonNode accountDetailBody = objectMapper.readTree(accountDetailResponse.getBody());
        assertEquals(0, accountDetailBody.path("code").asInt());
        assertEquals(accountId, accountDetailBody.path("data").path("accountId").asLong());
        assertEquals(account, accountDetailBody.path("data").path("account").asText());
        assertEquals("张三", accountDetailBody.path("data").path("name").asText());
        assertEquals(expectedMaskedPhone, accountDetailBody.path("data").path("phone").asText());
        assertEquals("BUYER", accountDetailBody.path("data").path("role").asText());
    }

    private String url(String path) {
        return "http://localhost:" + port + path;
    }
}
