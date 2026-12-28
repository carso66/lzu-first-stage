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
 * <p> @description 集成测试：SellerStatusIntegrationTest，验证卖家启停、非法状态与不存在卖家，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-12-22
 **/
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class SellerStatusIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void shouldDisableThenEnableSellerAndRejectInvalidOrMissingSeller() throws Exception {
        // Arrange - 注册卖家并登录，拿到 token 与 sellerId
        long nano = Math.abs(System.nanoTime());
        String suffix = String.format("%08d", nano % 100_000_000);
        String account = "sellerStatus" + nano;
        ResponseEntity<String> registerResponse = restTemplate.postForEntity(
                url("/api/sellers/register"),
                Map.of("account", account, "password", "123456",
                        "name", "启停卖家", "phone", "134" + suffix, "shopName", "启停店铺"),
                String.class);
        assertEquals(200, registerResponse.getStatusCode().value());
        JsonNode registerBody = objectMapper.readTree(registerResponse.getBody());
        assertEquals(0, registerBody.path("code").asInt());
        long sellerId = registerBody.path("data").path("sellerId").asLong();

        ResponseEntity<String> loginResponse = restTemplate.postForEntity(
                url("/api/accounts/login"),
                Map.of("account", account, "password", "123456"), String.class);
        assertEquals(200, loginResponse.getStatusCode().value());
        String token = objectMapper.readTree(loginResponse.getBody()).path("data").path("token").asText();
        assertFalse(token.isBlank());

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.setContentType(MediaType.APPLICATION_JSON);

        // Act - 禁用卖家
        ResponseEntity<String> disableResponse = restTemplate.exchange(
                url("/api/sellers/" + sellerId + "/status"), HttpMethod.PUT,
                new HttpEntity<>(Map.of("status", 0), headers), String.class);

        // Assert - 成功且详情状态为禁用
        assertEquals(200, disableResponse.getStatusCode().value());
        assertEquals(0, objectMapper.readTree(disableResponse.getBody()).path("code").asInt());
        ResponseEntity<String> disabledDetail = restTemplate.exchange(
                url("/api/sellers/" + sellerId), HttpMethod.GET,
                new HttpEntity<>(headers), String.class);
        assertEquals(200, disabledDetail.getStatusCode().value());
        assertEquals(0, objectMapper.readTree(disabledDetail.getBody()).path("data").path("status").asInt());

        // Act - 重新启用卖家
        ResponseEntity<String> enableResponse = restTemplate.exchange(
                url("/api/sellers/" + sellerId + "/status"), HttpMethod.PUT,
                new HttpEntity<>(Map.of("status", 1), headers), String.class);

        // Assert - 成功且详情状态为启用
        assertEquals(200, enableResponse.getStatusCode().value());
        assertEquals(0, objectMapper.readTree(enableResponse.getBody()).path("code").asInt());
        ResponseEntity<String> enabledDetail = restTemplate.exchange(
                url("/api/sellers/" + sellerId), HttpMethod.GET,
                new HttpEntity<>(headers), String.class);
        assertEquals(200, enabledDetail.getStatusCode().value());
        assertEquals(1, objectMapper.readTree(enabledDetail.getBody()).path("data").path("status").asInt());

        // Act - 非法状态值
        ResponseEntity<String> invalidResponse = restTemplate.exchange(
                url("/api/sellers/" + sellerId + "/status"), HttpMethod.PUT,
                new HttpEntity<>(Map.of("status", 9), headers), String.class);

        // Assert
        assertEquals(400, invalidResponse.getStatusCode().value());
        assertEquals(UserServiceErrorCode.STATUS_INVALID.getCode(),
                objectMapper.readTree(invalidResponse.getBody()).path("code").asInt());

        // Act - 启停不存在的卖家
        ResponseEntity<String> missingResponse = restTemplate.exchange(
                url("/api/sellers/999999999/status"), HttpMethod.PUT,
                new HttpEntity<>(Map.of("status", 0), headers), String.class);

        // Assert
        assertEquals(404, missingResponse.getStatusCode().value());
        assertEquals(UserServiceErrorCode.SELLER_NOT_FOUND.getCode(),
                objectMapper.readTree(missingResponse.getBody()).path("code").asInt());
    }

    private String url(String path) {
        return "http://localhost:" + port + path;
    }
}
