package com.xingyun.training.user.server;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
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

/**
 * <p> @description 集成测试：BuyerStatusIntegrationTest，验证买家启停、非法状态与不存在买家，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-12-22
 **/
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class BuyerStatusIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void shouldDisableThenEnableBuyerAndRejectInvalidOrMissingBuyer() throws Exception {
        // Arrange - 注册买家并登录，拿到 token 与 buyerId
        long nano = Math.abs(System.nanoTime());
        String suffix = String.format("%08d", nano % 100_000_000);
        String account = "buyerStatus" + nano;
        ResponseEntity<String> registerResponse = restTemplate.postForEntity(
                url("/api/buyers/register"),
                Map.of("account", account, "password", "123456",
                        "name", "启停买家", "phone", "133" + suffix),
                String.class);
        assertEquals(200, registerResponse.getStatusCode().value());
        JsonNode registerBody = objectMapper.readTree(registerResponse.getBody());
        assertEquals(0, registerBody.path("code").asInt());
        long buyerId = registerBody.path("data").path("buyerId").asLong();

        ResponseEntity<String> loginResponse = restTemplate.postForEntity(
                url("/api/accounts/login"),
                Map.of("account", account, "password", "123456"), String.class);
        assertEquals(200, loginResponse.getStatusCode().value());
        String token = objectMapper.readTree(loginResponse.getBody()).path("data").path("token").asText();
        assertFalse(token.isBlank());

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.setContentType(MediaType.APPLICATION_JSON);

        // Act - 禁用买家
        ResponseEntity<String> disableResponse = restTemplate.exchange(
                url("/api/buyers/" + buyerId + "/status"), HttpMethod.PUT,
                new HttpEntity<>(Map.of("status", 0), headers), String.class);

        // Assert - 成功且详情状态为禁用
        assertEquals(200, disableResponse.getStatusCode().value());
        assertEquals(0, objectMapper.readTree(disableResponse.getBody()).path("code").asInt());
        ResponseEntity<String> disabledDetail = restTemplate.exchange(
                url("/api/buyers/" + buyerId), HttpMethod.GET,
                new HttpEntity<>(headers), String.class);
        assertEquals(200, disabledDetail.getStatusCode().value());
        assertEquals(0, objectMapper.readTree(disabledDetail.getBody()).path("data").path("status").asInt());

        // Act - 重新启用买家
        ResponseEntity<String> enableResponse = restTemplate.exchange(
                url("/api/buyers/" + buyerId + "/status"), HttpMethod.PUT,
                new HttpEntity<>(Map.of("status", 1), headers), String.class);

        // Assert - 成功且详情状态为启用
        assertEquals(200, enableResponse.getStatusCode().value());
        assertEquals(0, objectMapper.readTree(enableResponse.getBody()).path("code").asInt());
        ResponseEntity<String> enabledDetail = restTemplate.exchange(
                url("/api/buyers/" + buyerId), HttpMethod.GET,
                new HttpEntity<>(headers), String.class);
        assertEquals(200, enabledDetail.getStatusCode().value());
        assertEquals(1, objectMapper.readTree(enabledDetail.getBody()).path("data").path("status").asInt());

        // Act - 非法状态值
        ResponseEntity<String> invalidResponse = restTemplate.exchange(
                url("/api/buyers/" + buyerId + "/status"), HttpMethod.PUT,
                new HttpEntity<>(Map.of("status", 9), headers), String.class);

        // Assert
        assertEquals(400, invalidResponse.getStatusCode().value());
        assertEquals(UserServiceErrorCode.STATUS_INVALID.getCode(),
                objectMapper.readTree(invalidResponse.getBody()).path("code").asInt());

        // Act - 启停不存在的买家
        ResponseEntity<String> missingResponse = restTemplate.exchange(
                url("/api/buyers/999999999/status"), HttpMethod.PUT,
                new HttpEntity<>(Map.of("status", 0), headers), String.class);

        // Assert
        assertEquals(404, missingResponse.getStatusCode().value());
        assertEquals(UserServiceErrorCode.BUYER_NOT_FOUND.getCode(),
                objectMapper.readTree(missingResponse.getBody()).path("code").asInt());
    }

    private String url(String path) {
        return "http://localhost:" + port + path;
    }
}
