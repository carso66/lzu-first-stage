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
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * <p> @description 集成测试：SellerDetailIntegrationTest，验证卖家详情的鉴权、字段脱敏与 404，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-12-22
 **/
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class SellerDetailIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void shouldReturnSellerDetailAndRejectUnknownSellerAndMissingToken() throws Exception {
        // Arrange - 注册卖家并登录获取 token
        long nano = Math.abs(System.nanoTime());
        String suffix = String.format("%08d", nano % 100_000_000);
        String account = "sellerDetail" + nano;
        String phone = "135" + suffix;
        String shopName = "详情测试店铺";
        ResponseEntity<String> registerResponse = restTemplate.postForEntity(
                url("/api/sellers/register"),
                Map.of("account", account, "password", "123456",
                        "name", "李四", "phone", phone, "shopName", shopName),
                String.class);
        assertEquals(200, registerResponse.getStatusCode().value());
        JsonNode registerBody = objectMapper.readTree(registerResponse.getBody());
        assertEquals(0, registerBody.path("code").asInt());
        long sellerId = registerBody.path("data").path("sellerId").asLong();
        long accountId = registerBody.path("data").path("accountId").asLong();

        ResponseEntity<String> loginResponse = restTemplate.postForEntity(
                url("/api/accounts/login"),
                Map.of("account", account, "password", "123456"),
                String.class);
        assertEquals(200, loginResponse.getStatusCode().value());
        String token = objectMapper.readTree(loginResponse.getBody())
                .path("data").path("token").asText();
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        HttpEntity<Void> authEntity = new HttpEntity<>(headers);

        // Act - 携带 token 查询卖家详情
        ResponseEntity<String> detailResponse = restTemplate.exchange(
                url("/api/sellers/" + sellerId), HttpMethod.GET, authEntity, String.class);

        // Assert - 详情字段与手机号脱敏
        assertEquals(200, detailResponse.getStatusCode().value());
        JsonNode detailBody = objectMapper.readTree(detailResponse.getBody());
        assertEquals(0, detailBody.path("code").asInt());
        JsonNode data = detailBody.path("data");
        assertEquals(sellerId, data.path("sellerId").asLong());
        assertEquals(accountId, data.path("accountId").asLong());
        assertEquals("李四", data.path("name").asText());
        assertEquals(MaskUtil.maskPhone(phone), data.path("phone").asText());
        assertEquals(shopName, data.path("shopName").asText());
        assertEquals(1, data.path("status").asInt());

        // Act - 查询不存在的卖家
        ResponseEntity<String> missingResponse = restTemplate.exchange(
                url("/api/sellers/999999999"), HttpMethod.GET, authEntity, String.class);

        // Assert - 返回 404 与 SELLER_NOT_FOUND
        assertEquals(404, missingResponse.getStatusCode().value());
        assertEquals(UserServiceErrorCode.SELLER_NOT_FOUND.getCode(),
                objectMapper.readTree(missingResponse.getBody()).path("code").asInt());

        // Act - 不带 token 查询详情
        ResponseEntity<String> unauthorizedResponse = restTemplate.getForEntity(
                url("/api/sellers/" + sellerId), String.class);

        // Assert - 返回 401 与 UNAUTHORIZED
        assertEquals(401, unauthorizedResponse.getStatusCode().value());
        assertEquals(UserServiceErrorCode.UNAUTHORIZED.getCode(),
                objectMapper.readTree(unauthorizedResponse.getBody()).path("code").asInt());
    }

    private String url(String path) {
        return "http://localhost:" + port + path;
    }
}
