package com.xingyun.training.user.server;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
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

/**
 * <p> @description 集成测试：BuyerUpdateIntegrationTest，验证买家资料修改的全量/局部更新、持久化、手机号脱敏与非法参数，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-12-22
 **/
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class BuyerUpdateIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void shouldUpdateBuyerProfilePartiallyAndRejectInvalidCooperationStatus() throws Exception {
        // Arrange - 注册买家并登录，拿到 token 与 buyerId
        long nano = Math.abs(System.nanoTime());
        String suffix = String.format("%08d", nano % 100_000_000);
        String account = "buyerUpdate" + nano;
        String originalPhone = "135" + suffix;
        String newPhone = "134" + suffix;
        ResponseEntity<String> registerResponse = restTemplate.postForEntity(
                url("/api/buyers/register"),
                Map.of("account", account, "password", "123456",
                        "name", "改资料买家", "phone", originalPhone),
                String.class);
        assertEquals(200, registerResponse.getStatusCode().value());
        JsonNode registerBody = objectMapper.readTree(registerResponse.getBody());
        assertEquals(0, registerBody.path("code").asInt());
        long buyerId = registerBody.path("data").path("buyerId").asLong();
        long accountId = registerBody.path("data").path("accountId").asLong();

        ResponseEntity<String> loginResponse = restTemplate.postForEntity(
                url("/api/accounts/login"),
                Map.of("account", account, "password", "123456"), String.class);
        assertEquals(200, loginResponse.getStatusCode().value());
        String token = objectMapper.readTree(loginResponse.getBody()).path("data").path("token").asText();
        assertFalse(token.isBlank());

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.setContentType(MediaType.APPLICATION_JSON);

        // Act - 同时修改姓名、手机号和合作状态
        ResponseEntity<String> updateResponse = restTemplate.exchange(
                url("/api/buyers/" + buyerId), HttpMethod.PUT,
                new HttpEntity<>(Map.of("name", "李四",
                        "phone", newPhone, "cooperationStatus", 2), headers),
                String.class);

        // Assert - 返回更新后的字段，手机号已脱敏
        assertEquals(200, updateResponse.getStatusCode().value());
        JsonNode updateBody = objectMapper.readTree(updateResponse.getBody());
        assertEquals(0, updateBody.path("code").asInt());
        JsonNode updateData = updateBody.path("data");
        assertEquals(buyerId, updateData.path("buyerId").asLong());
        assertEquals(accountId, updateData.path("accountId").asLong());
        assertEquals("李四", updateData.path("name").asText());
        assertEquals(MaskUtil.maskPhone(newPhone), updateData.path("phone").asText());
        assertEquals(1, updateData.path("status").asInt());
        assertEquals(2, updateData.path("cooperationStatus").asInt());

        // Act - 只修改姓名，验证局部更新不覆盖其他字段
        ResponseEntity<String> partialResponse = restTemplate.exchange(
                url("/api/buyers/" + buyerId), HttpMethod.PUT,
                new HttpEntity<>(Map.of("name", "王五"), headers), String.class);

        // Assert - 手机号与合作状态保持不变
        assertEquals(200, partialResponse.getStatusCode().value());
        JsonNode partialData = objectMapper.readTree(partialResponse.getBody()).path("data");
        assertEquals("王五", partialData.path("name").asText());
        assertEquals(MaskUtil.maskPhone(newPhone), partialData.path("phone").asText());
        assertEquals(2, partialData.path("cooperationStatus").asInt());

        // Act - 查询详情确认修改已持久化
        ResponseEntity<String> detailResponse = restTemplate.exchange(
                url("/api/buyers/" + buyerId), HttpMethod.GET,
                new HttpEntity<>(headers), String.class);

        // Assert
        assertEquals(200, detailResponse.getStatusCode().value());
        JsonNode detailData = objectMapper.readTree(detailResponse.getBody()).path("data");
        assertEquals("王五", detailData.path("name").asText());
        assertEquals(MaskUtil.maskPhone(newPhone), detailData.path("phone").asText());
        assertEquals(2, detailData.path("cooperationStatus").asInt());

        // Act - 非法合作状态
        ResponseEntity<String> invalidResponse = restTemplate.exchange(
                url("/api/buyers/" + buyerId), HttpMethod.PUT,
                new HttpEntity<>(Map.of("cooperationStatus", 9), headers), String.class);

        // Assert
        assertEquals(400, invalidResponse.getStatusCode().value());
        assertEquals(UserServiceErrorCode.COOPERATION_STATUS_INVALID.getCode(),
                objectMapper.readTree(invalidResponse.getBody()).path("code").asInt());

        // Act - 修改不存在的买家
        ResponseEntity<String> missingResponse = restTemplate.exchange(
                url("/api/buyers/999999999"), HttpMethod.PUT,
                new HttpEntity<>(Map.of("name", "无人"), headers), String.class);

        // Assert
        assertEquals(404, missingResponse.getStatusCode().value());
        assertEquals(UserServiceErrorCode.BUYER_NOT_FOUND.getCode(),
                objectMapper.readTree(missingResponse.getBody()).path("code").asInt());
    }

    private String url(String path) {
        return "http://localhost:" + port + path;
    }
}
