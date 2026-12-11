package com.xingyun.training.user.server;

import com.fasterxml.jackson.databind.JsonNode;
import com.xingyun.training.user.common.domain.constants.UserApiConstants;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * <p> @description 卖家注册、账号管理和双表事务的真实 HTTP 集成测试。
 *
 * @author : 训练项目组
 * @date : 2026-12-10
 **/
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.datasource.url=jdbc:h2:mem:w1_seller_test;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE")
class SellerRegisterIntegrationTest {

    private static final String PASSWORD = "seller-pass-01";
    private static final String NEW_PASSWORD = "seller-pass-02";

    @Autowired
    private TestRestTemplate http;
    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void configureHttpClient() {
        http.getRestTemplate().setRequestFactory(new JdkClientHttpRequestFactory());
    }

    @Test
    void registersAndReturnsNormalizedConflictForAccountOrPhone() {
        JsonNode registered = register("  seller-conflict  ", " 13100000001 ", "conflict-shop");
        long sellerId = registered.path("sellerId").asLong();
        long accountId = registered.path("accountId").asLong();
        assertTrue(sellerId > 0);
        assertTrue(accountId > 0);
        assertEquals("131****0001", registered.path("phone").asText());
        assertFalse(registered.has("password"));
        assertFalse(registered.has("passwordHash"));
        assertEquals("SELLER", jdbc.queryForObject("SELECT role FROM account WHERE id = ?", String.class, accountId));
        assertEquals(accountId, jdbc.queryForObject("SELECT account_id FROM seller WHERE id = ?", Long.class, sellerId));

        var accountConflict = http.postForEntity(UserApiConstants.SELLER_REGISTER,
                sellerRequest("seller-conflict", "13100000002", "duplicate-login"), JsonNode.class);
        var phoneConflict = http.postForEntity(UserApiConstants.SELLER_REGISTER,
                sellerRequest("seller-conflict-alt", "13100000001", "duplicate-phone"), JsonNode.class);
        assertError(accountConflict, HttpStatus.CONFLICT, UserServiceErrorCode.ACCOUNT_EXISTS);
        assertError(phoneConflict, HttpStatus.CONFLICT, UserServiceErrorCode.PHONE_EXISTS);
        assertEquals(0, countAccounts("seller-conflict-alt"));
    }

    @Test
    void rollsBackAccountWhenSellerInsertFails() {
        var request = sellerRequest("seller-rollback", "13100000003", "rollback-shop");
        jdbc.execute("ALTER TABLE seller ADD CONSTRAINT chk_w1_rollback CHECK (shop_name <> 'rollback-shop')");
        try {
            var rejected = http.postForEntity(UserApiConstants.SELLER_REGISTER, request, JsonNode.class);

            assertError(rejected, HttpStatus.INTERNAL_SERVER_ERROR, UserServiceErrorCode.INTERNAL_ERROR);
            assertEquals(0, countAccounts("seller-rollback"));
            assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM seller WHERE phone = ?",
                    Integer.class, "13100000003"));
        } finally {
            jdbc.execute("ALTER TABLE seller DROP CONSTRAINT chk_w1_rollback");
        }

        assertTrue(data(http.postForEntity(UserApiConstants.SELLER_REGISTER, request, JsonNode.class))
                .path("sellerId").asLong() > 0);
    }

    @Test
    void permitsOnlyOneConcurrentRegistrationForSameAccount() throws Exception {
        var request = sellerRequest("seller-concurrent", "13100000004", "concurrent-shop");
        var first = CompletableFuture.supplyAsync(
                () -> http.postForEntity(UserApiConstants.SELLER_REGISTER, request, JsonNode.class));
        var second = CompletableFuture.supplyAsync(
                () -> http.postForEntity(UserApiConstants.SELLER_REGISTER, request, JsonNode.class));

        CompletableFuture.allOf(first, second).get(15, TimeUnit.SECONDS);

        assertEquals(1, Stream.of(first.join(), second.join()).filter(r -> r.getStatusCode() == HttpStatus.OK).count());
        assertEquals(1, Stream.of(first.join(), second.join()).filter(r -> r.getStatusCode() == HttpStatus.CONFLICT).count());
        assertEquals(1, countAccounts("seller-concurrent"));
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM seller WHERE phone = ?",
                Integer.class, "13100000004"));
    }

    @Test
    void verifiesSellerDetailPaginationAndOwnerMaintenance() {
        JsonNode created = register("seller-maintain", "13100000005", "old-shop");
        long sellerId = created.path("sellerId").asLong();
        long accountId = created.path("accountId").asLong();
        String token = login("seller-maintain", PASSWORD);
        String detail = UserApiConstants.SELLER_BASE + "/" + sellerId;
        String buyerToken = registerBuyerAndLogin("w1-buyer-owner", "buyer-owner", "13100000009");

        assertError(http.getForEntity(detail, JsonNode.class), HttpStatus.UNAUTHORIZED,
                UserServiceErrorCode.UNAUTHORIZED);
        assertError(call(HttpMethod.PUT, detail, buyerToken, Map.of("shopName", "forbidden")),
                HttpStatus.FORBIDDEN, UserServiceErrorCode.FORBIDDEN);
        assertEquals("old-shop", data(call(HttpMethod.GET, detail, token, null)).path("shopName").asText());
        var changed = data(call(HttpMethod.PUT, detail, token, Map.of("shopName", "renamed-shop")));
        assertEquals("renamed-shop", changed.path("shopName").asText());
        assertEquals("seller-name", changed.path("name").asText());
        assertEquals("131****0005", changed.path("phone").asText());
        data(call(HttpMethod.PUT, detail, token, Map.of("name", "renamed-name", "phone", " 13100000006 ")));
        assertEquals("13100000006", jdbc.queryForObject("SELECT phone FROM account WHERE id = ?", String.class, accountId));
        assertEquals("renamed-name", jdbc.queryForObject("SELECT name FROM account WHERE id = ?", String.class, accountId));
        assertEquals("13100000006", jdbc.queryForObject("SELECT phone FROM seller WHERE id = ?", String.class, sellerId));

        JsonNode page = data(call(HttpMethod.GET,
                UserApiConstants.SELLER_PAGE + "?keyword=renamed-shop&status=1&page=1&size=1", token, null));
        assertEquals(1, page.path("total").asLong());
        assertEquals(1, page.path("size").asInt());
        assertEquals(sellerId, page.path("list").get(0).path("sellerId").asLong());
        data(call(HttpMethod.PUT, detail + "/status", token, Map.of("status", 0)));
        assertEquals(0, data(call(HttpMethod.GET, detail, token, null)).path("status").asInt());
        assertEquals(1, jdbc.queryForObject("SELECT status FROM account WHERE id = ?", Integer.class, accountId));
    }

    @Test
    void verifiesAccountPasswordStatusAndBothOtherPages() {
        long accountId = register("seller-account", "13100000007", "account-shop").path("accountId").asLong();
        String token = login("seller-account", PASSWORD);
        String accountPath = UserApiConstants.ACCOUNT_BASE + "/" + accountId;
        String buyerToken = registerBuyerAndLogin("w1-buyer-page", "buyer-page-name", "13100000010");

        var page = data(call(HttpMethod.GET, UserApiConstants.ACCOUNT_PAGE + "?keyword=seller-account", token, null));
        assertEquals(1, page.path("total").asLong());
        assertEquals(accountId, page.path("list").get(0).path("accountId").asLong());
        var buyerPage = data(call(HttpMethod.GET, UserApiConstants.BUYER_PAGE + "?keyword=buyer-page-name", token, null));
        assertEquals(1, buyerPage.path("total").asLong());
        assertTrue(buyerPage.path("list").get(0).path("accountId").asLong() > 0);

        assertError(call(HttpMethod.PUT, accountPath + "/password", buyerToken,
                Map.of("oldPassword", PASSWORD, "newPassword", NEW_PASSWORD)),
                HttpStatus.FORBIDDEN, UserServiceErrorCode.ONLY_MODIFY_SELF_PASSWORD);
        assertError(call(HttpMethod.PUT, accountPath + "/status", buyerToken, Map.of("status", 0)),
                HttpStatus.FORBIDDEN, UserServiceErrorCode.ONLY_OPERATE_SELF_ACCOUNT);
        assertError(call(HttpMethod.PUT, accountPath + "/password", token,
                Map.of("oldPassword", "wrong", "newPassword", NEW_PASSWORD)),
                HttpStatus.BAD_REQUEST, UserServiceErrorCode.PASSWORD_ERROR);
        data(call(HttpMethod.PUT, accountPath + "/password", token,
                Map.of("oldPassword", PASSWORD, "newPassword", NEW_PASSWORD)));
        assertError(loginResponse("seller-account", PASSWORD), HttpStatus.UNAUTHORIZED, UserServiceErrorCode.LOGIN_FAILED);
        String newToken = login("seller-account", NEW_PASSWORD);
        assertError(call(HttpMethod.PUT, accountPath + "/status", newToken, Map.of("status", 9)),
                HttpStatus.BAD_REQUEST, UserServiceErrorCode.STATUS_INVALID);
        data(call(HttpMethod.PUT, accountPath + "/status", newToken, Map.of("status", 0)));
        assertError(loginResponse("seller-account", NEW_PASSWORD), HttpStatus.FORBIDDEN,
                UserServiceErrorCode.ACCOUNT_DISABLED);
    }

    @Test
    void returnsConsistentErrorsForInvalidInputAndMissingResources() {
        register("seller-errors", "13100000008", "error-shop");
        String token = login("seller-errors", PASSWORD);
        assertError(http.postForEntity(UserApiConstants.SELLER_REGISTER,
                        sellerRequest("seller-invalid", "123", "valid-shop"), JsonNode.class),
                HttpStatus.BAD_REQUEST, UserServiceErrorCode.PARAM_ERROR);
        assertError(call(HttpMethod.POST, UserApiConstants.SELLER_REGISTER, null, "{broken"),
                HttpStatus.BAD_REQUEST, UserServiceErrorCode.PARAM_ERROR);
        assertError(call(HttpMethod.GET, UserApiConstants.SELLER_PAGE + "?size=0", token, null),
                HttpStatus.BAD_REQUEST, UserServiceErrorCode.PARAM_ERROR);
        assertError(call(HttpMethod.GET, UserApiConstants.ACCOUNT_BASE + "/999999", token, null),
                HttpStatus.NOT_FOUND, UserServiceErrorCode.ACCOUNT_NOT_FOUND);
        assertError(call(HttpMethod.GET, UserApiConstants.SELLER_BASE + "/999999", token, null),
                HttpStatus.NOT_FOUND, UserServiceErrorCode.SELLER_NOT_FOUND);
    }

    private JsonNode register(String account, String phone, String shopName) {
        return data(http.postForEntity(UserApiConstants.SELLER_REGISTER,
                sellerRequest(account, phone, shopName), JsonNode.class));
    }

    private Map<String, String> sellerRequest(String account, String phone, String shopName) {
        return Map.of("account", account, "password", PASSWORD, "name", "seller-name", "phone", phone, "shopName", shopName);
    }

    private String registerBuyerAndLogin(String account, String name, String phone) {
        data(http.postForEntity(UserApiConstants.BUYER_REGISTER, Map.of("account", account, "password", PASSWORD,
                "name", name, "phone", phone), JsonNode.class));
        return login(account, PASSWORD);
    }

    private int countAccounts(String account) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM account WHERE account = ?", Integer.class, account);
    }

    private String login(String account, String password) {
        String token = data(loginResponse(account, password)).path("token").asText();
        assertFalse(token.isBlank());
        return token;
    }

    private ResponseEntity<JsonNode> loginResponse(String account, String password) {
        return http.postForEntity(UserApiConstants.ACCOUNT_LOGIN, Map.of("account", account, "password", password),
                JsonNode.class);
    }

    private ResponseEntity<JsonNode> call(HttpMethod method, String path, String token, Object body) {
        HttpHeaders headers = new HttpHeaders();
        if (token != null) {
            headers.setBearerAuth(token);
        }
        if (body != null) {
            headers.setContentType(MediaType.APPLICATION_JSON);
        }
        return http.exchange(path, method, new HttpEntity<>(body, headers), JsonNode.class);
    }

    private JsonNode data(ResponseEntity<JsonNode> response) {
        assertEquals(HttpStatus.OK, response.getStatusCode());
        JsonNode body = response.getBody();
        assertNotNull(body);
        assertEquals(0, body.path("code").asInt(-1));
        return body.path("data");
    }

    private void assertError(ResponseEntity<JsonNode> response, HttpStatus status, UserServiceErrorCode code) {
        assertEquals(status, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(code.getCode(), response.getBody().path("code").asInt());
    }
}
