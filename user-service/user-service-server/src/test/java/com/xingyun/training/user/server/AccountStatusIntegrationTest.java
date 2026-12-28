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
 * <p> @description 集成测试：AccountStatusIntegrationTest，验证账号启停接口的本人校验、禁用登录与重新启用，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-12-19
 **/
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AccountStatusIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void shouldDisableThenEnableAccountAndRejectOperatingOtherAccount() throws Exception {
        // Arrange - 注册买家并登录，拿到 token 与账号 id
        long nano = Math.abs(System.nanoTime());
        String suffix = String.format("%08d", nano % 100_000_000);
        String account = "statusBuyer" + nano;
        String password = "123456";
        ResponseEntity<String> registerResponse = restTemplate.postForEntity(
                url("/api/buyers/register"),
                Map.of("account", account, "password", password,
                        "name", "启停测试买家", "phone", "138" + suffix),
                String.class);
        assertEquals(200, registerResponse.getStatusCode().value());
        JsonNode registerBody = objectMapper.readTree(registerResponse.getBody());
        assertEquals(0, registerBody.path("code").asInt());
        long accountId = registerBody.path("data").path("accountId").asLong();

        ResponseEntity<String> loginResponse = restTemplate.postForEntity(
                url("/api/accounts/login"),
                Map.of("account", account, "password", password), String.class);
        assertEquals(200, loginResponse.getStatusCode().value());
        String token = objectMapper.readTree(loginResponse.getBody()).path("data").path("token").asText();
        assertFalse(token.isBlank());

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.setContentType(MediaType.APPLICATION_JSON);

        // Arrange - 用当前登录人创建一个账号，用来验证不能操作他人账号
        ResponseEntity<String> createResponse = restTemplate.postForEntity(
                url("/api/accounts/create"),
                new HttpEntity<>(Map.of(
                        "account", "statusSeller" + nano,
                        "password", "654321",
                        "name", "启停测试卖家",
                        "phone", "139" + suffix,
                        "role", "SELLER"), headers),
                String.class);
        assertEquals(200, createResponse.getStatusCode().value());
        JsonNode createBody = objectMapper.readTree(createResponse.getBody());
        assertEquals(0, createBody.path("code").asInt());
        long otherAccountId = createBody.path("data").path("accountId").asLong();

        // Act - 操作他人账号的启停
        ResponseEntity<String> otherResponse = restTemplate.exchange(
                url("/api/accounts/" + otherAccountId + "/status"),
                HttpMethod.PUT, new HttpEntity<>(Map.of("status", 0), headers), String.class);

        // Assert - 拒绝并返回 ONLY_OPERATE_SELF_ACCOUNT
        assertEquals(400, otherResponse.getStatusCode().value());
        assertEquals(UserServiceErrorCode.ONLY_OPERATE_SELF_ACCOUNT.getCode(),
                objectMapper.readTree(otherResponse.getBody()).path("code").asInt());

        // Act - 非法状态值
        ResponseEntity<String> invalidResponse = restTemplate.exchange(
                url("/api/accounts/" + accountId + "/status"),
                HttpMethod.PUT, new HttpEntity<>(Map.of("status", 9), headers), String.class);

        // Assert - 返回 STATUS_INVALID
        assertEquals(400, invalidResponse.getStatusCode().value());
        assertEquals(UserServiceErrorCode.STATUS_INVALID.getCode(),
                objectMapper.readTree(invalidResponse.getBody()).path("code").asInt());

        // Act - 禁用本人账号
        ResponseEntity<String> disableResponse = restTemplate.exchange(
                url("/api/accounts/" + accountId + "/status"),
                HttpMethod.PUT, new HttpEntity<>(Map.of("status", 0), headers), String.class);

        // Assert - 更新成功，详情状态为禁用，且登录返回 403 ACCOUNT_DISABLED
        assertEquals(200, disableResponse.getStatusCode().value());
        assertEquals(0, objectMapper.readTree(disableResponse.getBody()).path("code").asInt());

        ResponseEntity<String> detailResponse = restTemplate.exchange(
                url("/api/accounts/" + accountId), HttpMethod.GET, new HttpEntity<>(headers), String.class);
        assertEquals(200, detailResponse.getStatusCode().value());
        JsonNode detailBody = objectMapper.readTree(detailResponse.getBody());
        assertEquals(0, detailBody.path("code").asInt());
        assertEquals(0, detailBody.path("data").path("status").asInt());

        ResponseEntity<String> disabledLoginResponse = restTemplate.postForEntity(
                url("/api/accounts/login"),
                Map.of("account", account, "password", password), String.class);
        assertEquals(403, disabledLoginResponse.getStatusCode().value());
        JsonNode disabledLoginBody = objectMapper.readTree(disabledLoginResponse.getBody());
        assertEquals(UserServiceErrorCode.ACCOUNT_DISABLED.getCode(), disabledLoginBody.path("code").asInt());

        // Act - 重新启用本人账号
        ResponseEntity<String> enableResponse = restTemplate.exchange(
                url("/api/accounts/" + accountId + "/status"),
                HttpMethod.PUT, new HttpEntity<>(Map.of("status", 1), headers), String.class);

        // Assert - 更新成功，且禁用后可重新登录拿到 token
        assertEquals(200, enableResponse.getStatusCode().value());
        assertEquals(0, objectMapper.readTree(enableResponse.getBody()).path("code").asInt());

        ResponseEntity<String> enabledLoginResponse = restTemplate.postForEntity(
                url("/api/accounts/login"),
                Map.of("account", account, "password", password), String.class);
        assertEquals(200, enabledLoginResponse.getStatusCode().value());
        JsonNode enabledLoginBody = objectMapper.readTree(enabledLoginResponse.getBody());
        assertEquals(0, enabledLoginBody.path("code").asInt());
        assertFalse(enabledLoginBody.path("data").path("token").asText().isBlank());
    }

    private String url(String path) {
        return "http://localhost:" + port + path;
    }
}
