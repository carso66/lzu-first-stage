package com.xingyun.training.user.server;

import com.fasterxml.jackson.databind.JsonNode;
import com.xingyun.training.user.application.ability.TokenAbilityProvider;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.common.util.MaskUtil;
import com.xingyun.training.user.domain.aggregate.account.valueobject.UserContext;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.*;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import static org.junit.jupiter.api.Assertions.*;

/** 第一周接口验收：真实 HTTP、JWT、BCrypt 和 H2，不替换业务层或仓储。 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class Week1AcceptanceTest {
    private static final AtomicLong NUMBER = new AtomicLong(Math.abs(System.nanoTime() % 90_000_000));
    @LocalServerPort private int port;
    private TestRestTemplate http;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private TokenAbilityProvider tokenAbilityProvider;

    @BeforeEach
    void prepareHttpClient() {
        // 使用 JDK HttpClient，让预期的 401 响应也能正常读取响应体。
        http = new TestRestTemplate();
        http.getRestTemplate().setRequestFactory(new JdkClientHttpRequestFactory());
    }

    @Test
    void loginAccountBuyerAndSellerChainAndSellerManagement() {
        // 准备：内存库没有初始账号，先注册一个买家用于登录。
        Map<String, Object> starter = registration("buyer");
        JsonNode starterData = success(send(HttpMethod.POST, "/api/buyers/register", starter, null));
        String token = login(starter);
        long starterAccountId = starterData.path("accountId").asLong();
        assertEquals(starter.get("account"),
                success(get("/api/accounts/" + starterAccountId, token)).path("account").asText());

        // 正式验收：登录后，注册买家并查询买家详情。
        Map<String, Object> buyerRequest = registration("buyer");
        JsonNode buyer = success(send(HttpMethod.POST, "/api/buyers/register", buyerRequest, null));
        JsonNode buyerDetail = success(get("/api/buyers/" + buyer.path("buyerId").asLong(), token));
        assertEquals(buyer.path("accountId").asLong(), buyerDetail.path("accountId").asLong());
        assertEquals(MaskUtil.maskPhone((String) buyerRequest.get("phone")), buyerDetail.path("phone").asText());
        assertPage("/api/buyers/page?keyword=" + buyerRequest.get("name") + "&status=1", token, 1);
        assertPage("/api/buyers/page?keyword=" + buyerRequest.get("phone") + "&status=0", token, 0);

        // 注册卖家、登录、查询卖家和账号详情，确认关联及角色。
        Map<String, Object> sellerRequest = registration("seller");
        JsonNode seller = success(send(HttpMethod.POST, "/api/sellers/register", sellerRequest, null));
        long sellerId = seller.path("sellerId").asLong();
        long sellerAccountId = seller.path("accountId").asLong();
        JsonNode sellerLogin = loginData(sellerRequest);
        assertEquals(sellerAccountId, sellerLogin.required("accountId").longValue());
        assertEquals(sellerId, sellerLogin.required("userId").longValue());
        String sellerToken = sellerLogin.required("token").asText();
        UserContext identity = tokenAbilityProvider.getDefault().parse(sellerToken);
        assertEquals(sellerAccountId, identity.getAccountId());
        assertEquals(sellerId, identity.getUserId());
        assertEquals("SELLER", identity.getRole());
        JsonNode detail = success(get("/api/sellers/" + sellerId, sellerToken));
        assertEquals(sellerAccountId, detail.path("accountId").asLong());
        assertEquals(sellerRequest.get("shopName"), detail.path("shopName").asText());
        assertEquals(MaskUtil.maskPhone((String) sellerRequest.get("phone")), detail.path("phone").asText());
        assertEquals("SELLER", success(get("/api/accounts/" + sellerAccountId, sellerToken)).path("role").asText());

        // 单独修改店铺名，姓名/手机号仍保留；重复提交不应再次更新时间。
        String newShop = "updated" + sellerRequest.get("account");
        JsonNode updated = success(send(HttpMethod.PUT, "/api/sellers/" + sellerId,
                Map.of("shopName", newShop), sellerToken));
        assertEquals(newShop, updated.path("shopName").asText());
        assertEquals(sellerRequest.get("name"), updated.path("name").asText());
        assertEquals(detail.path("phone"), updated.path("phone"));
        Long updateTime = jdbc.queryForObject("select updated_at from seller where id = ?", Long.class, sellerId);
        success(send(HttpMethod.PUT, "/api/sellers/" + sellerId, Map.of("shopName", newShop), sellerToken));
        assertEquals(updateTime, jdbc.queryForObject("select updated_at from seller where id = ?", Long.class, sellerId));

        // 再注册同店铺名的卖家，用不同状态验证 (姓名 OR 手机 OR 店铺) AND 状态。
        Map<String, Object> secondRequest = registration("seller");
        secondRequest.put("shopName", newShop);
        JsonNode second = success(send(HttpMethod.POST, "/api/sellers/register", secondRequest, null));
        long secondId = second.path("sellerId").asLong();
        success(send(HttpMethod.PUT, "/api/sellers/" + secondId + "/status", Map.of("status", 0), sellerToken));
        JsonNode disabled = success(get("/api/sellers/" + secondId, sellerToken));
        assertEquals(0, disabled.path("status").asInt(-1));
        assertPage("/api/sellers/page?keyword=" + newShop + "&status=1", token, 1);
        assertPage("/api/sellers/page?keyword=" + newShop + "&status=0", token, 1);
        assertPage("/api/sellers/page?keyword=" + sellerRequest.get("name") + "&status=0", token, 0);
        assertPage("/api/sellers/page?keyword=" + sellerRequest.get("phone") + "&status=1", token, 1);
        JsonNode page = success(get("/api/sellers/page?keyword=" + newShop + "&page=2&size=1", token));
        assertEquals(2, page.path("total").asLong());
        assertEquals(2, page.path("page").asInt());
        assertEquals(1, page.path("size").asInt());
        assertEquals(sellerId, page.path("list").get(0).path("sellerId").asLong());
        success(send(HttpMethod.PUT, "/api/sellers/" + secondId + "/status", Map.of("status", 1), sellerToken));
        assertEquals(1, success(get("/api/sellers/" + secondId, token)).path("status").asInt(-1));

        assertPage("/api/accounts/page?keyword=" + sellerRequest.get("account") + "&status=1", token, 1);
        assertPage("/api/accounts/page?keyword=" + sellerRequest.get("account") + "&status=0", token, 0);
        JsonNode empty = success(get("/api/sellers/page?keyword=definitelyMissingWeek1&page=3&size=5", token));
        assertEquals(0, empty.path("total").asLong());
        assertEquals(3, empty.path("page").asInt());
        assertEquals(5, empty.path("size").asInt());
        assertTrue(empty.path("list").isEmpty());
    }

    @Test
    void passwordAndAccountStatusWorkAfterPersistence() {
        Map<String, Object> request = registration("buyer");
        JsonNode buyer = success(send(HttpMethod.POST, "/api/buyers/register", request, null));
        long accountId = buyer.path("accountId").asLong();
        String token = login(request);
        error(send(HttpMethod.PUT, "/api/accounts/" + accountId + "/password",
                Map.of("oldPassword", "wrong", "newPassword", "654321"), token),
                400, UserServiceErrorCode.PASSWORD_ERROR);
        login(request); // 改密失败时原密码仍可用。
        success(send(HttpMethod.PUT, "/api/accounts/" + accountId + "/password",
                Map.of("oldPassword", "123456", "newPassword", "654321"), token));
        error(send(HttpMethod.POST, "/api/accounts/login",
                Map.of("account", request.get("account"), "password", "123456"), null),
                401, UserServiceErrorCode.LOGIN_FAILED);
        request.put("password", "654321");
        token = login(request);
        String hash = jdbc.queryForObject("select password_hash from account where id = ?", String.class, accountId);
        assertNotEquals("654321", hash);
        assertNotNull(hash);
        assertTrue(hash.startsWith("$2"));

        success(send(HttpMethod.PUT, "/api/accounts/" + accountId + "/status", Map.of("status", 0), token));
        assertEquals(0, success(get("/api/accounts/" + accountId, token)).path("status").asInt(-1));
        error(send(HttpMethod.POST, "/api/accounts/login",
                Map.of("account", request.get("account"), "password", request.get("password")), null),
                403, UserServiceErrorCode.ACCOUNT_DISABLED);
        // 项目现有规则：已签发 Token 在到期前仍有效，可用于恢复本人状态。
        success(send(HttpMethod.PUT, "/api/accounts/" + accountId + "/status", Map.of("status", 1), token));
        login(request);
    }

    @Test
    void duplicateRegistrationsAndMissingTokenAreRejected() {
        Map<String, Object> request = registration("seller");
        success(send(HttpMethod.POST, "/api/sellers/register", request, null));
        error(send(HttpMethod.POST, "/api/sellers/register", request, null), 409, UserServiceErrorCode.ACCOUNT_EXISTS);
        Map<String, Object> samePhone = registration("seller");
        samePhone.put("phone", request.get("phone"));
        error(send(HttpMethod.POST, "/api/sellers/register", samePhone, null),
                409, UserServiceErrorCode.DUPLICATE_ACCOUNT_OR_PHONE);
        assertEquals(0, jdbc.queryForObject("select count(*) from account where account = ?",
                Integer.class, samePhone.get("account")));
        error(get("/api/sellers/page", null), 401, UserServiceErrorCode.UNAUTHORIZED);
        error(get("/api/buyers/page", "invalid-token"), 401, UserServiceErrorCode.UNAUTHORIZED);
    }

    @Test
    void missingRecordsInvalidStatusAndSelfRestrictionsHaveExpectedErrors() {
        Map<String, Object> request = registration("buyer");
        JsonNode buyer = success(send(HttpMethod.POST, "/api/buyers/register", request, null));
        String token = login(request);
        long ownId = buyer.path("accountId").asLong();
        long missing = Long.MAX_VALUE;
        error(get("/api/accounts/" + missing, token), 404, UserServiceErrorCode.ACCOUNT_NOT_FOUND);
        error(get("/api/buyers/" + missing, token), 404, UserServiceErrorCode.BUYER_NOT_FOUND);
        error(get("/api/sellers/" + missing, token), 404, UserServiceErrorCode.SELLER_NOT_FOUND);
        error(send(HttpMethod.PUT, "/api/sellers/" + missing, Map.of("shopName", "不存在"), token),
                404, UserServiceErrorCode.SELLER_NOT_FOUND);
        error(send(HttpMethod.PUT, "/api/sellers/" + missing + "/status", Map.of("status", 0), token),
                404, UserServiceErrorCode.SELLER_NOT_FOUND);
        error(send(HttpMethod.PUT, "/api/accounts/" + ownId + "/status", Map.of("status", 2), token),
                400, UserServiceErrorCode.STATUS_INVALID);
        error(send(HttpMethod.PUT, "/api/sellers/" + missing + "/status", Map.of("status", 2), token),
                400, UserServiceErrorCode.STATUS_INVALID);
        // 保留教学项目现有的本人操作错误码及 HTTP 400 映射。
        error(send(HttpMethod.PUT, "/api/accounts/" + missing + "/status", Map.of("status", 0), token),
                400, UserServiceErrorCode.ONLY_OPERATE_SELF_ACCOUNT);
        error(send(HttpMethod.PUT, "/api/accounts/" + missing + "/password",
                Map.of("oldPassword", "123456", "newPassword", "654321"), token),
                400, UserServiceErrorCode.ONLY_MODIFY_SELF_PASSWORD);
    }

    private Map<String, Object> registration(String type) {
        long number = NUMBER.incrementAndGet();
        Map<String, Object> request = new HashMap<>();
        request.put("account", type + number);
        request.put("password", "123456");
        request.put("name", "person" + number);
        request.put("phone", "139" + String.format("%08d", number % 100_000_000));
        if ("seller".equals(type)) {
            request.put("shopName", "shop" + number);
        }
        return request;
    }

    private String login(Map<String, Object> request) {
        String token = loginData(request).path("token").asText();
        assertFalse(token.isBlank());
        return token;
    }

    private JsonNode loginData(Map<String, Object> request) {
        return success(send(HttpMethod.POST, "/api/accounts/login",
                Map.of("account", request.get("account"), "password", request.get("password")), null));
    }

    private ResponseEntity<JsonNode> get(String path, String token) {
        return send(HttpMethod.GET, path, null, token);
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
        JsonNode body = response.getBody();
        assertNotNull(body);
        assertEquals(0, body.path("code").asInt(-1), body.toString());
        return body.path("data");
    }

    private void error(ResponseEntity<JsonNode> response, int status, UserServiceErrorCode code) {
        assertEquals(status, response.getStatusCode().value(), () -> String.valueOf(response.getBody()));
        assertNotNull(response.getBody());
        assertEquals(code.getCode(), response.getBody().path("code").asInt(-1));
    }

    private void assertPage(String path, String token, long expectedTotal) {
        JsonNode page = success(get(path, token));
        assertEquals(expectedTotal, page.path("total").asLong(-1), page.toString());
        assertEquals(expectedTotal, page.path("list").size());
    }

    @Test
    void buyerLoginUsesProfileIdWhenAccountAndBuyerIdsDiffer() {
        success(send(HttpMethod.POST, "/api/sellers/register", registration("seller"), null));
        Map<String, Object> request = registration("buyer");
        JsonNode buyer = success(send(HttpMethod.POST, "/api/buyers/register", request, null));
        long accountId = buyer.required("accountId").asLong();
        long buyerId = buyer.required("buyerId").asLong();
        org.junit.jupiter.api.Assertions.assertNotEquals(accountId, buyerId);

        JsonNode loggedIn = loginData(request);
        String token = loggedIn.required("token").asText();
        UserContext identity = tokenAbilityProvider.getDefault().parse(token);

        assertEquals(accountId, loggedIn.required("accountId").asLong());
        assertEquals(buyerId, loggedIn.required("userId").asLong());
        assertEquals(accountId, identity.getAccountId());
        assertEquals(buyerId, identity.getUserId());
        JsonNode profile = success(get("/api/buyers/" + identity.getUserId(), token));
        assertEquals(accountId, profile.required("accountId").asLong());
    }
}
