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
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * <p> @description 集成测试：SellerRegisterIntegrationTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-11-29
 **/
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class SellerRegisterIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void registerLoginAndQueryDetail() throws Exception {
        // Arrange
        long nano = System.nanoTime();
        String account = "seller" + nano;
        String phone = "138" + String.format("%08d", Math.abs(nano % 100_000_000));
        String expectedMaskedPhone = MaskUtil.maskPhone(phone);

        Map<String, Object> register = Map.of(
                "account", account,
                "password", "123456",
                "name", "李四",
                "phone", phone,
                "shopName", "兰州优选旗舰店"
        );

        // Act - 1: 注册卖家并获取 sellerId / accountId
        ResponseEntity<String> registerResponse = restTemplate.postForEntity(
                url("/api/sellers/register"), register, String.class);

        // Assert - 1
        assertEquals(200, registerResponse.getStatusCode().value());
        JsonNode registerBody = objectMapper.readTree(registerResponse.getBody());
        assertEquals(0, registerBody.path("code").asInt());
        long sellerId = registerBody.path("data").path("sellerId").asLong();
        long accountId = registerBody.path("data").path("accountId").asLong();
        assertTrue(sellerId > 0);
        assertTrue(accountId > 0);
        assertEquals(expectedMaskedPhone, registerBody.path("data").path("phone").asText());
        assertEquals("李四", registerBody.path("data").path("name").asText());
        assertEquals("兰州优选旗舰店", registerBody.path("data").path("shopName").asText());

        // Act - 2: 登录获取 Token
        Map<String, Object> login = Map.of("account", account, "password", "123456");
        ResponseEntity<String> loginResponse = restTemplate.postForEntity(
                url("/api/accounts/login"), login, String.class);
        assertEquals(200, loginResponse.getStatusCode().value());

        JsonNode loginBody = objectMapper.readTree(loginResponse.getBody());
        assertEquals(0, loginBody.path("code").asInt());
        String token = loginBody.path("data").path("token").asText();
        assertFalse(token.isBlank());
        assertEquals(accountId, loginBody.path("data").path("accountId").asLong());
        assertEquals(sellerId, loginBody.path("data").path("identityId").asLong());

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Void> authEntity = new HttpEntity<>(headers);

        // Act - 3: 查询卖家详情与账号详情
        ResponseEntity<String> sellerDetailResponse = restTemplate.exchange(
                url("/api/sellers/" + sellerId), HttpMethod.GET, authEntity, String.class);
        ResponseEntity<String> accountDetailResponse = restTemplate.exchange(
                url("/api/accounts/" + accountId), HttpMethod.GET, authEntity, String.class);

        // Assert - 3: 验证卖家详情与账号详情及手机号脱敏
        assertEquals(200, sellerDetailResponse.getStatusCode().value());
        JsonNode sellerDetailBody = objectMapper.readTree(sellerDetailResponse.getBody());
        assertEquals(0, sellerDetailBody.path("code").asInt());
        assertEquals(sellerId, sellerDetailBody.path("data").path("sellerId").asLong());
        assertEquals(accountId, sellerDetailBody.path("data").path("accountId").asLong());
        assertEquals("李四", sellerDetailBody.path("data").path("name").asText());
        assertEquals(expectedMaskedPhone, sellerDetailBody.path("data").path("phone").asText());
        assertEquals("兰州优选旗舰店", sellerDetailBody.path("data").path("shopName").asText());

        assertEquals(200, accountDetailResponse.getStatusCode().value());
        JsonNode accountDetailBody = objectMapper.readTree(accountDetailResponse.getBody());
        assertEquals(0, accountDetailBody.path("code").asInt());
        assertEquals(accountId, accountDetailBody.path("data").path("accountId").asLong());
        assertEquals(account, accountDetailBody.path("data").path("account").asText());
        assertEquals("李四", accountDetailBody.path("data").path("name").asText());
        assertEquals(expectedMaskedPhone, accountDetailBody.path("data").path("phone").asText());
        assertEquals("SELLER", accountDetailBody.path("data").path("role").asText());
    }

    @Test
    void registerShouldReturn409WhenAccountExists() throws Exception {
        // Arrange
        long nano = System.nanoTime();
        String account = "seller" + nano;
        String phone = "138" + String.format("%08d", Math.abs(nano % 100_000_000));
        Map<String, Object> first = Map.of(
                "account", account, "password", "123456", "name", "李四",
                "phone", phone, "shopName", "兰州优选旗舰店");
        assertEquals(200, restTemplate.postForEntity(
                url("/api/sellers/register"), first, String.class).getStatusCode().value());

        String anotherPhone = "139" + String.format("%08d", Math.abs((nano + 1) % 100_000_000));
        Map<String, Object> duplicate = Map.of(
                "account", account, "password", "123456", "name", "李四",
                "phone", anotherPhone, "shopName", "兰州优选旗舰店");

        // Act
        ResponseEntity<String> response = restTemplate.postForEntity(
                url("/api/sellers/register"), duplicate, String.class);

        // Assert
        assertEquals(409, response.getStatusCode().value());
        JsonNode body = objectMapper.readTree(response.getBody());
        assertEquals(UserServiceErrorCode.ACCOUNT_EXISTS.getCode(), body.path("code").asInt());
    }

    @Test
    void registerShouldReturn409WhenPhoneExists() throws Exception {
        // Arrange
        long nano = System.nanoTime();
        String phone = "138" + String.format("%08d", Math.abs(nano % 100_000_000));
        Map<String, Object> first = Map.of(
                "account", "sellerA" + nano, "password", "123456", "name", "李四",
                "phone", phone, "shopName", "兰州优选旗舰店");
        assertEquals(200, restTemplate.postForEntity(
                url("/api/sellers/register"), first, String.class).getStatusCode().value());

        Map<String, Object> duplicate = Map.of(
                "account", "sellerB" + nano, "password", "123456", "name", "王五",
                "phone", phone, "shopName", "兰州优选旗舰店");

        // Act
        ResponseEntity<String> response = restTemplate.postForEntity(
                url("/api/sellers/register"), duplicate, String.class);

        // Assert
        assertEquals(409, response.getStatusCode().value());
        JsonNode body = objectMapper.readTree(response.getBody());
        assertEquals(UserServiceErrorCode.PHONE_EXISTS.getCode(), body.path("code").asInt());
    }

    @Test
    void registerShouldReturn400WhenShopNameBlank() throws Exception {
        // Arrange
        long nano = System.nanoTime();
        Map<String, Object> register = Map.of(
                "account", "seller" + nano,
                "password", "123456",
                "name", "李四",
                "phone", "138" + String.format("%08d", Math.abs(nano % 100_000_000)),
                "shopName", "");

        // Act
        ResponseEntity<String> response = restTemplate.postForEntity(
                url("/api/sellers/register"), register, String.class);

        // Assert
        assertEquals(400, response.getStatusCode().value());
        JsonNode body = objectMapper.readTree(response.getBody());
        assertEquals(UserServiceErrorCode.PARAM_ERROR.getCode(), body.path("code").asInt());
    }

    @Test
    void registerShouldRollbackBothTablesWhenSellerWriteFails() throws Exception {
        // Arrange
        cleanTables();
        long nano = System.nanoTime();
        Map<String, Object> register = Map.of(
                "account", "seller" + nano,
                "password", "123456",
                "name", "李四",
                "phone", "138" + String.format("%08d", Math.abs(nano % 100_000_000)),
                "shopName", "x".repeat(200));

        // Act: shop_name 超长，account 写入成功后 seller 写入失败，应触发事务回滚
        ResponseEntity<String> response = restTemplate.postForEntity(
                url("/api/sellers/register"), register, String.class);

        // Assert: 返回 500，且 account 与 seller 两表均无残留记录
        assertEquals(500, response.getStatusCode().value());
        JsonNode body = objectMapper.readTree(response.getBody());
        assertEquals(UserServiceErrorCode.INTERNAL_ERROR.getCode(), body.path("code").asInt());
        assertEquals(0, countRows("account"));
        assertEquals(0, countRows("seller"));
    }

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    private int countRows(String table) {
        Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class);
        return count == null ? 0 : count;
    }

    private void cleanTables() {
        jdbcTemplate.update("DELETE FROM seller");
        jdbcTemplate.update("DELETE FROM buyer");
        jdbcTemplate.update("DELETE FROM account");
    }
}
