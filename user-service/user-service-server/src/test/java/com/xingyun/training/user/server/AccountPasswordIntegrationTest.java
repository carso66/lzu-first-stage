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

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * <p> @description 集成测试：AccountPasswordIntegrationTest，验证改密接口的本人校验、原密码校验与新密码登录，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-12-19
 **/
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AccountPasswordIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void shouldChangePasswordAndRejectOtherAccountOrWrongOldPassword() throws Exception {
        // Arrange - 注册买家并用原密码登录，拿到 token 与账号 id
        long nano = Math.abs(System.nanoTime());
        String suffix = String.format("%08d", nano % 100_000_000);
        String account = "pwdBuyer" + nano;
        String oldPassword = "123456";
        String newPassword = "654321";
        ResponseEntity<String> registerResponse = restTemplate.postForEntity(
                url("/api/buyers/register"),
                Map.of("account", account, "password", oldPassword,
                        "name", "改密测试买家", "phone", "138" + suffix),
                String.class);
        assertEquals(200, registerResponse.getStatusCode().value());
        JsonNode registerBody = objectMapper.readTree(registerResponse.getBody());
        assertEquals(0, registerBody.path("code").asInt());
        long accountId = registerBody.path("data").path("accountId").asLong();

        ResponseEntity<String> loginResponse = restTemplate.postForEntity(
                url("/api/accounts/login"),
                Map.of("account", account, "password", oldPassword), String.class);
        assertEquals(200, loginResponse.getStatusCode().value());
        String token = objectMapper.readTree(loginResponse.getBody()).path("data").path("token").asText();
        assertFalse(token.isBlank());

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.setContentType(MediaType.APPLICATION_JSON);

        // Arrange - 用当前登录人创建一个账号，用来验证不能修改他人密码
        ResponseEntity<String> createResponse = restTemplate.postForEntity(
                url("/api/accounts/create"),
                new HttpEntity<>(Map.of(
                        "account", "pwdSeller" + nano,
                        "password", "111111",
                        "name", "改密测试卖家",
                        "phone", "139" + suffix,
                        "role", "SELLER"), headers),
                String.class);
        assertEquals(200, createResponse.getStatusCode().value());
        JsonNode createBody = objectMapper.readTree(createResponse.getBody());
        assertEquals(0, createBody.path("code").asInt());
        long otherAccountId = createBody.path("data").path("accountId").asLong();

        // Act - 修改他人密码
        ResponseEntity<String> otherResponse = restTemplate.exchange(
                url("/api/accounts/" + otherAccountId + "/password"),
                HttpMethod.PUT,
                new HttpEntity<>(Map.of("oldPassword", oldPassword, "newPassword", newPassword), headers),
                String.class);

        // Assert - 拒绝并返回 ONLY_MODIFY_SELF_PASSWORD
        assertEquals(400, otherResponse.getStatusCode().value());
        assertEquals(UserServiceErrorCode.ONLY_MODIFY_SELF_PASSWORD.getCode(),
                objectMapper.readTree(otherResponse.getBody()).path("code").asInt());

        // Act - 原密码错误
        ResponseEntity<String> wrongOldResponse = restTemplate.exchange(
                url("/api/accounts/" + accountId + "/password"),
                HttpMethod.PUT,
                new HttpEntity<>(Map.of("oldPassword", "wrong-old", "newPassword", newPassword), headers),
                String.class);

        // Assert - 返回 PASSWORD_ERROR
        assertEquals(400, wrongOldResponse.getStatusCode().value());
        assertEquals(UserServiceErrorCode.PASSWORD_ERROR.getCode(),
                objectMapper.readTree(wrongOldResponse.getBody()).path("code").asInt());

        // Act - 本人用正确的原密码修改密码
        ResponseEntity<String> changeResponse = restTemplate.exchange(
                url("/api/accounts/" + accountId + "/password"),
                HttpMethod.PUT,
                new HttpEntity<>(Map.of("oldPassword", oldPassword, "newPassword", newPassword), headers),
                String.class);

        // Assert - 改密成功
        assertEquals(200, changeResponse.getStatusCode().value());
        assertEquals(0, objectMapper.readTree(changeResponse.getBody()).path("code").asInt());

        // Act - 分别用旧密码、新密码走 HTTP 登录
        // 旧密码登录返回 401，JDK HttpURLConnection 在流式请求下会抛 HttpRetryException，这里用 JDK HttpClient 读取响应体
        HttpClient httpClient = HttpClient.newHttpClient();
        HttpRequest oldLoginRequest = HttpRequest.newBuilder(URI.create(url("/api/accounts/login")))
                .header("Content-Type", MediaType.APPLICATION_JSON_VALUE)
                .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(
                        Map.of("account", account, "password", oldPassword))))
                .build();
        HttpResponse<String> oldLoginResponse = httpClient.send(
                oldLoginRequest, HttpResponse.BodyHandlers.ofString());
        ResponseEntity<String> newLoginResponse = restTemplate.postForEntity(
                url("/api/accounts/login"),
                Map.of("account", account, "password", newPassword), String.class);

        // Assert - 旧密码登录返回 401 LOGIN_FAILED，新密码登录成功
        assertEquals(401, oldLoginResponse.statusCode());
        assertEquals(UserServiceErrorCode.LOGIN_FAILED.getCode(),
                objectMapper.readTree(oldLoginResponse.body()).path("code").asInt());
        assertEquals(200, newLoginResponse.getStatusCode().value());
        JsonNode newLoginBody = objectMapper.readTree(newLoginResponse.getBody());
        assertEquals(0, newLoginBody.path("code").asInt());
        assertFalse(newLoginBody.path("data").path("token").asText().isBlank());
    }

    private String url(String path) {
        return "http://localhost:" + port + path;
    }
}
