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
 * <p> @description 集成测试：SellerUpdateIntegrationTest，验证卖家资料的全量/局部更新、持久化、手机号脱敏、账号表不同步与 404，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-12-22
 **/
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class SellerUpdateIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void shouldUpdateSellerProfilePartiallyAndRejectMissingSeller() throws Exception {
        // Arrange - 注册卖家并登录，拿到 token、sellerId 与 accountId
        long nano = Math.abs(System.nanoTime());
        String suffix = String.format("%08d", nano % 100_000_000);
        String account = "sellerUpdate" + nano;
        String originalPhone = "131" + suffix;
        String newPhone = "130" + suffix;
        String originalShopName = "原店铺" + nano;
        ResponseEntity<String> registerResponse = restTemplate.postForEntity(
                url("/api/sellers/register"),
                Map.of("account", account, "password", "123456",
                        "name", "原卖家", "phone", originalPhone, "shopName", originalShopName),
                String.class);
        assertEquals(200, registerResponse.getStatusCode().value());
        JsonNode registerBody = objectMapper.readTree(registerResponse.getBody());
        assertEquals(0, registerBody.path("code").asInt());
        long sellerId = registerBody.path("data").path("sellerId").asLong();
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

        // Act - 同时修改姓名、手机号和店铺名
        ResponseEntity<String> updateResponse = restTemplate.exchange(
                url("/api/sellers/" + sellerId), HttpMethod.PUT,
                new HttpEntity<>(Map.of("name", "李四",
                        "phone", newPhone, "shopName", "新店铺"), headers),
                String.class);

        // Assert - 返回更新后的字段，手机号已脱敏
        assertEquals(200, updateResponse.getStatusCode().value());
        JsonNode updateBody = objectMapper.readTree(updateResponse.getBody());
        assertEquals(0, updateBody.path("code").asInt());
        JsonNode updateData = updateBody.path("data");
        assertEquals(sellerId, updateData.path("sellerId").asLong());
        assertEquals(accountId, updateData.path("accountId").asLong());
        assertEquals("李四", updateData.path("name").asText());
        assertEquals(MaskUtil.maskPhone(newPhone), updateData.path("phone").asText());
        assertEquals("新店铺", updateData.path("shopName").asText());
        assertEquals(1, updateData.path("status").asInt());

        // Act - 只修改店铺名，验证局部更新不覆盖其他字段
        ResponseEntity<String> partialResponse = restTemplate.exchange(
                url("/api/sellers/" + sellerId), HttpMethod.PUT,
                new HttpEntity<>(Map.of("shopName", "只改店铺"), headers), String.class);

        // Assert - 姓名与手机号保持不变
        assertEquals(200, partialResponse.getStatusCode().value());
        JsonNode partialData = objectMapper.readTree(partialResponse.getBody()).path("data");
        assertEquals("李四", partialData.path("name").asText());
        assertEquals(MaskUtil.maskPhone(newPhone), partialData.path("phone").asText());
        assertEquals("只改店铺", partialData.path("shopName").asText());

        // Act - 查询详情确认修改已持久化
        ResponseEntity<String> detailResponse = restTemplate.exchange(
                url("/api/sellers/" + sellerId), HttpMethod.GET,
                new HttpEntity<>(headers), String.class);

        // Assert
        assertEquals(200, detailResponse.getStatusCode().value());
        JsonNode detailData = objectMapper.readTree(detailResponse.getBody()).path("data");
        assertEquals("李四", detailData.path("name").asText());
        assertEquals(MaskUtil.maskPhone(newPhone), detailData.path("phone").asText());
        assertEquals("只改店铺", detailData.path("shopName").asText());

        // Assert - 修改只写 seller 表，account 表姓名与手机号保持注册时的值
        ResponseEntity<String> accountDetailResponse = restTemplate.exchange(
                url("/api/accounts/" + accountId), HttpMethod.GET,
                new HttpEntity<>(headers), String.class);
        assertEquals(200, accountDetailResponse.getStatusCode().value());
        JsonNode accountData = objectMapper.readTree(accountDetailResponse.getBody()).path("data");
        assertEquals("原卖家", accountData.path("name").asText());
        assertEquals(MaskUtil.maskPhone(originalPhone), accountData.path("phone").asText());

        // Act - 修改不存在的卖家
        ResponseEntity<String> missingResponse = restTemplate.exchange(
                url("/api/sellers/999999999"), HttpMethod.PUT,
                new HttpEntity<>(Map.of("name", "无人"), headers), String.class);

        // Assert
        assertEquals(404, missingResponse.getStatusCode().value());
        assertEquals(UserServiceErrorCode.SELLER_NOT_FOUND.getCode(),
                objectMapper.readTree(missingResponse.getBody()).path("code").asInt());
    }

    private String url(String path) {
        return "http://localhost:" + port + path;
    }
}
