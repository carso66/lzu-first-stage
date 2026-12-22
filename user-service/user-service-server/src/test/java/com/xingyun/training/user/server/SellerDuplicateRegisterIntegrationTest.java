package com.xingyun.training.user.server;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * <p> @description 集成测试：SellerDuplicateRegisterIntegrationTest，验证重复账号与重复手机号注册卖家返回 409 及精确业务码，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-12-22
 **/
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class SellerDuplicateRegisterIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void shouldRejectDuplicateAccountAndDuplicatePhoneWith409() throws Exception {
        // Arrange - 先注册一个卖家
        long nano = Math.abs(System.nanoTime());
        String suffix = String.format("%08d", nano % 100_000_000);
        String account = "duplicateSeller" + nano;
        String phone = "137" + suffix;
        ResponseEntity<String> firstResponse = restTemplate.postForEntity(
                url("/api/sellers/register"),
                Map.of("account", account, "password", "123456",
                        "name", "重复注册卖家", "phone", phone, "shopName", "重复注册店铺"),
                String.class);
        assertEquals(200, firstResponse.getStatusCode().value());
        assertEquals(0, objectMapper.readTree(firstResponse.getBody()).path("code").asInt());

        // Act - 使用相同账号、不同手机号注册
        ResponseEntity<String> duplicateAccountResponse = restTemplate.postForEntity(
                url("/api/sellers/register"),
                Map.of("account", account, "password", "123456",
                        "name", "重复账号卖家", "phone", "136" + suffix, "shopName", "重复账号店铺"),
                String.class);

        // Assert - 账号已存在，返回 409
        assertEquals(409, duplicateAccountResponse.getStatusCode().value());
        assertEquals(UserServiceErrorCode.ACCOUNT_EXISTS.getCode(),
                objectMapper.readTree(duplicateAccountResponse.getBody()).path("code").asInt());

        // Act - 使用不同账号、相同手机号注册
        ResponseEntity<String> duplicatePhoneResponse = restTemplate.postForEntity(
                url("/api/sellers/register"),
                Map.of("account", "duplicateSellerOther" + nano, "password", "123456",
                        "name", "重复手机号卖家", "phone", phone, "shopName", "重复手机号店铺"),
                String.class);

        // Assert - 手机号唯一索引冲突，返回 409 与统一业务码
        assertEquals(409, duplicatePhoneResponse.getStatusCode().value());
        assertEquals(UserServiceErrorCode.DUPLICATE_ACCOUNT_OR_PHONE.getCode(),
                objectMapper.readTree(duplicatePhoneResponse.getBody()).path("code").asInt());
    }

    private String url(String path) {
        return "http://localhost:" + port + path;
    }
}
