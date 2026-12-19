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
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * <p> @description 按账号查询卖家接口集成测试：本人/他人/不存在/无 Token/禁用状态。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class SellerAccountIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void detailByAccountIdEnforcesOwnershipAuthAndEffectiveEnabled() throws Exception {
        long nano = System.nanoTime();
        Registered seller = registerSeller("seller" + nano, "138" + suffix(nano));
        Registered otherSeller = registerSeller("sellerB" + nano, "139" + suffix(nano));
        Registered buyer = registerBuyer("buyer" + nano, "137" + suffix(nano));
        String sellerToken = login(seller.account());
        String otherToken = login(otherSeller.account());
        String buyerToken = login(buyer.account());

        // 本人成功且 effectiveEnabled=true
        ResponseEntity<String> own = get("/api/sellers/account/" + seller.accountId(), sellerToken);
        assertEquals(200, own.getStatusCode().value());
        JsonNode ownData = objectMapper.readTree(own.getBody()).path("data");
        assertEquals(seller.accountId(), ownData.path("accountId").asLong());
        assertTrue(ownData.path("effectiveEnabled").asBoolean());

        // 他人查询 403、买家本人账号无卖家档案 404、无 Token 401
        ResponseEntity<String> other = get("/api/sellers/account/" + seller.accountId(), otherToken);
        assertEquals(403, other.getStatusCode().value());
        assertEquals(UserServiceErrorCode.FORBIDDEN.getCode(),
                objectMapper.readTree(other.getBody()).path("code").asInt());

        ResponseEntity<String> missingSeller = get("/api/sellers/account/" + buyer.accountId(), buyerToken);
        assertEquals(404, missingSeller.getStatusCode().value());
        assertEquals(UserServiceErrorCode.SELLER_NOT_FOUND.getCode(),
                objectMapper.readTree(missingSeller.getBody()).path("code").asInt());

        ResponseEntity<String> noToken = restTemplate.exchange(
                url("/api/sellers/account/" + seller.accountId()), HttpMethod.GET,
                HttpEntity.EMPTY, String.class);
        assertEquals(401, noToken.getStatusCode().value());

        // seller 禁用后 effectiveEnabled=false
        jdbcTemplate.update("UPDATE seller SET status = 0 WHERE account_id = ?", seller.accountId());
        JsonNode sellerDisabled = objectMapper.readTree(
                get("/api/sellers/account/" + seller.accountId(), sellerToken).getBody()).path("data");
        assertFalse(sellerDisabled.path("effectiveEnabled").asBoolean());

        // seller 恢复、account 禁用后仍为 false
        jdbcTemplate.update("UPDATE seller SET status = 1 WHERE account_id = ?", seller.accountId());
        jdbcTemplate.update("UPDATE account SET status = 0 WHERE id = ?", seller.accountId());
        JsonNode accountDisabled = objectMapper.readTree(
                get("/api/sellers/account/" + seller.accountId(), sellerToken).getBody()).path("data");
        assertFalse(accountDisabled.path("effectiveEnabled").asBoolean());
    }

    private Registered registerSeller(String account, String phone) throws Exception {
        ResponseEntity<String> response = restTemplate.postForEntity(url("/api/sellers/register"),
                Map.of("account", account, "password", "123456", "name", "李四",
                        "phone", phone, "shopName", "兰州优选旗舰店"), String.class);
        assertEquals(200, response.getStatusCode().value());
        JsonNode data = objectMapper.readTree(response.getBody()).path("data");
        return new Registered(account, data.path("sellerId").asLong(), data.path("accountId").asLong());
    }

    private Registered registerBuyer(String account, String phone) throws Exception {
        ResponseEntity<String> response = restTemplate.postForEntity(url("/api/buyers/register"),
                Map.of("account", account, "password", "123456", "name", "张三",
                        "phone", phone), String.class);
        assertEquals(200, response.getStatusCode().value());
        JsonNode data = objectMapper.readTree(response.getBody()).path("data");
        return new Registered(account, data.path("buyerId").asLong(), data.path("accountId").asLong());
    }

    private String login(String account) throws Exception {
        ResponseEntity<String> response = restTemplate.postForEntity(url("/api/accounts/login"),
                Map.of("account", account, "password", "123456"), String.class);
        assertEquals(200, response.getStatusCode().value());
        return objectMapper.readTree(response.getBody()).path("data").path("token").asText();
    }

    private ResponseEntity<String> get(String path, String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        return restTemplate.exchange(url(path), HttpMethod.GET,
                new HttpEntity<>(headers), String.class);
    }

    private String suffix(long nano) {
        return String.format("%08d", Math.abs(nano % 100_000_000));
    }

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    private record Registered(String account, long sellerId, long accountId) {
    }
}
