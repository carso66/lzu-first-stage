package com.xingyun.training.user.server;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 卖家注册集成测试：启动测试服务，经过接口、业务代码和本地 H2 数据库。
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class SellerRegisterIntegrationTest {

    // 测试服务使用随机端口，避免与自己启动的 8081 服务冲突。
    @LocalServerPort
    private int port;

    // Spring 提供的 HTTP 客户端，用来自动发送请求。
    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void registerShouldReturnSellerInformation() {
        // Arrange（准备）：每次使用不同的账号，避免重复注册。
        long number = System.nanoTime();
        String account = "seller" + number;
        String phone = "138" + String.format("%08d", Math.abs(number % 100_000_000));
        Map<String, Object> request = Map.of(
                "account", account,
                "password", "123456",
                "name", "张三",
                "phone", phone,
                "shopName", "测试店铺"
        );

        // Act（执行）：相当于在 Swagger 中填写 JSON 后点击 Execute。
        ResponseEntity<JsonNode> response = restTemplate.postForEntity(
                "http://localhost:" + port + "/api/sellers/register", request, JsonNode.class);

        // Assert（检查）：先检查 HTTP 状态，再检查响应 JSON 中的业务结果。
        assertEquals(200, response.getStatusCode().value());
        JsonNode body = response.getBody();
        assertNotNull(body);
        assertEquals(0, body.path("code").asInt(-1));

        JsonNode data = body.path("data");
        assertTrue(data.path("sellerId").asLong() > 0);
        assertTrue(data.path("accountId").asLong() > 0);
        assertEquals("张三", data.path("name").asText());
        assertEquals("测试店铺", data.path("shopName").asText());
        assertEquals(1, data.path("status").asInt(-1));
    }
}
