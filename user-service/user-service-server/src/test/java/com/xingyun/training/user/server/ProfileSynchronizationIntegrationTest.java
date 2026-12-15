package com.xingyun.training.user.server;

import com.fasterxml.jackson.databind.JsonNode;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.common.util.MaskUtil;
import org.junit.jupiter.api.BeforeEach;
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
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 真实 HTTP 验证买卖家与账号资料同步，手机号冲突时两表均回滚。
 *
 * @author 训练项目组
 * @date 2026-12-14
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.datasource.url=jdbc:h2:mem:week1_profile_sync;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE")
class ProfileSynchronizationIntegrationTest {
    private static final AtomicLong NUMBER = new AtomicLong(Math.abs(System.nanoTime() % 90_000_000));

    @LocalServerPort
    private int port;
    @Autowired
    private JdbcTemplate jdbc;
    private TestRestTemplate http;

    @BeforeEach
    void prepareHttpClient() {
        http = new TestRestTemplate();
        http.getRestTemplate().setRequestFactory(new JdkClientHttpRequestFactory());
    }

    @Test
    void buyerNameAndPhoneStayConsistentWithAccount() {
        assertSuccessfulSynchronization("buyers");
    }

    @Test
    void sellerNameAndPhoneStayConsistentWithAccount() {
        assertSuccessfulSynchronization("sellers");
    }

    @Test
    void duplicatePhoneRollsBackBuyerAndAccount() {
        assertDuplicatePhoneRollsBack("buyers");
    }

    @Test
    void duplicatePhoneRollsBackSellerAndAccount() {
        assertDuplicatePhoneRollsBack("sellers");
    }

    /**
     * 验证只改姓名、只改手机号及只改档案专属字段时的行为。
     */
    private void assertSuccessfulSynchronization(String route) {
        // Arrange：通过接口注册，保存账号的登录字段作为对照。
        Map<String, Object> request = registration(route);
        JsonNode registered = success(send(HttpMethod.POST, "/api/" + route + "/register", request, null));
        long profileId = registered.path(idField(route)).asLong();
        long accountId = registered.path("accountId").asLong();
        String profilePath = "/api/" + route + "/" + profileId;
        String token = login(request);
        Map<String, Object> loginFieldsBefore = loginFields(accountId);
        String expectedName = "同步后的姓名";
        String expectedPhone = nextPhone();

        // Act：只传姓名，手机号必须保留。
        success(send(HttpMethod.PUT, profilePath, Map.of("name", expectedName), token));
        // Assert：两个详情接口均返回新姓名和原手机号。
        assertProfileAndAccount(profilePath, accountId, token, expectedName, (String) request.get("phone"));

        // Act：只传手机号，姓名必须保留。
        success(send(HttpMethod.PUT, profilePath, Map.of("phone", expectedPhone), token));
        // Assert：接口脱敏字段与数据库原始字段均正确。
        assertProfileAndAccount(profilePath, accountId, token, expectedName, expectedPhone);
        assertEquals(expectedPhone, jdbc.queryForObject(
                "select phone from account where id = ?", String.class, accountId));
        assertEquals(expectedPhone, jdbc.queryForObject(
                "select phone from " + table(route) + " where id = ?", String.class, profileId));

        // Act：空白姓名/手机号不覆盖原值，只修改合作状态或店铺名称。
        Long accountUpdatedAt = jdbc.queryForObject(
                "select updated_at from account where id = ?", Long.class, accountId);
        Map<String, Object> profileOnly = new HashMap<>();
        profileOnly.put("name", " ");
        profileOnly.put("phone", " ");
        if ("buyers".equals(route)) {
            profileOnly.put("cooperationStatus", 2);
        } else {
            profileOnly.put("shopName", "修改后的店铺");
        }
        JsonNode result = success(send(HttpMethod.PUT, profilePath, profileOnly, token));
        // Assert：账号保持原值，不产生无变化更新，登录字段不被覆盖。
        assertProfileAndAccount(profilePath, accountId, token, expectedName, expectedPhone);
        assertEquals(accountUpdatedAt, jdbc.queryForObject(
                "select updated_at from account where id = ?", Long.class, accountId));
        assertEquals(loginFieldsBefore, loginFields(accountId));
        if ("buyers".equals(route)) {
            assertEquals(2, result.path("cooperationStatus").asInt());
        } else {
            assertEquals("修改后的店铺", result.path("shopName").asText());
        }
        login(request);
    }

    /**
     * 档案先更新，账号随后因唯一索引冲突失败，整个事务必须回滚。
     */
    private void assertDuplicatePhoneRollsBack(String route) {
        // Arrange：另一个角色占用手机号，验证全局手机号唯一性。
        String otherRoute = "buyers".equals(route) ? "sellers" : "buyers";
        Map<String, Object> owner = registration(otherRoute);
        success(send(HttpMethod.POST, "/api/" + otherRoute + "/register", owner, null));
        Map<String, Object> target = registration(route);
        JsonNode registered = success(send(HttpMethod.POST, "/api/" + route + "/register", target, null));
        long profileId = registered.path(idField(route)).asLong();
        long accountId = registered.path("accountId").asLong();
        String profilePath = "/api/" + route + "/" + profileId;
        String token = login(target);
        Map<String, Object> profileBefore = jdbc.queryForMap(
                "select * from " + table(route) + " where id = ?", profileId);
        Map<String, Object> accountBefore = jdbc.queryForMap(
                "select * from account where id = ?", accountId);
        Map<String, Object> update = new HashMap<>();
        update.put("name", "不应保存的姓名");
        update.put("phone", owner.get("phone"));
        if ("buyers".equals(route)) {
            update.put("cooperationStatus", 2);
        } else {
            update.put("shopName", "不应保存的店铺");
        }

        // Act：账号同步时会违反手机号唯一索引。
        ResponseEntity<JsonNode> response = send(HttpMethod.PUT, profilePath, update, token);

        // Assert：返回冲突，姓名、手机号、档案专属字段及时间戳全部回滚。
        assertEquals(409, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals(UserServiceErrorCode.DUPLICATE_ACCOUNT_OR_PHONE.getCode(),
                response.getBody().path("code").asInt());
        assertEquals(profileBefore, jdbc.queryForMap(
                "select * from " + table(route) + " where id = ?", profileId));
        assertEquals(accountBefore, jdbc.queryForMap(
                "select * from account where id = ?", accountId));
        assertProfileAndAccount(profilePath, accountId, token,
                (String) target.get("name"), (String) target.get("phone"));
    }

    private void assertProfileAndAccount(String path, long accountId, String token, String name, String phone) {
        JsonNode profile = success(send(HttpMethod.GET, path, null, token));
        JsonNode account = success(send(HttpMethod.GET, "/api/accounts/" + accountId, null, token));
        assertEquals(name, profile.path("name").asText());
        assertEquals(name, account.path("name").asText());
        assertEquals(MaskUtil.maskPhone(phone), profile.path("phone").asText());
        assertEquals(MaskUtil.maskPhone(phone), account.path("phone").asText());
        assertEquals(accountId, profile.path("accountId").asLong());
    }

    private Map<String, Object> loginFields(long accountId) {
        return jdbc.queryForMap(
                "select account, password_hash, status, role, created_at, version from account where id = ?", accountId);
    }

    private Map<String, Object> registration(String route) {
        Map<String, Object> request = new HashMap<>();
        request.put("account", "sync" + route + NUMBER.incrementAndGet());
        request.put("password", "123456");
        request.put("name", "原姓名");
        request.put("phone", nextPhone());
        if ("sellers".equals(route)) {
            request.put("shopName", "原店铺");
        }
        return request;
    }

    private String nextPhone() {
        return "136" + String.format("%08d", NUMBER.incrementAndGet() % 100_000_000);
    }

    private String table(String route) {
        return "buyers".equals(route) ? "buyer" : "seller";
    }

    private String idField(String route) {
        return "buyers".equals(route) ? "buyerId" : "sellerId";
    }

    private String login(Map<String, Object> request) {
        JsonNode data = success(send(HttpMethod.POST, "/api/accounts/login",
                Map.of("account", request.get("account"), "password", request.get("password")), null));
        String token = data.path("token").asText();
        assertFalse(token.isBlank());
        return token;
    }

    private ResponseEntity<JsonNode> send(HttpMethod method, String path, Object body, String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (token != null) {
            headers.setBearerAuth(token);
        }
        return http.exchange("http://localhost:" + port + path, method, new HttpEntity<>(body, headers), JsonNode.class);
    }

    private JsonNode success(ResponseEntity<JsonNode> response) {
        assertEquals(200, response.getStatusCode().value(), () -> String.valueOf(response.getBody()));
        assertNotNull(response.getBody());
        assertEquals(0, response.getBody().path("code").asInt(-1));
        return response.getBody().path("data");
    }
}
