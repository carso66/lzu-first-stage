package com.xingyun.training.user.server;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xingyun.training.user.application.ability.TokenAbilityProvider;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.exception.BizException;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.aggregate.account.repository.AccountRepository;
import com.xingyun.training.user.domain.aggregate.account.valueobject.UserContext;
import com.xingyun.training.user.domain.aggregate.buyer.repository.BuyerRepository;
import com.xingyun.training.user.domain.aggregate.seller.repository.SellerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.JdkClientHttpRequestFactory;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * <p> @description W1 用户服务 HTTP 和 H2 集成测试。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class W1UserIntegrationTest {

    private static final String PASSWORD = "old-password";

    @LocalServerPort
    private int port;

    private TestRestTemplate http;
    @Autowired
    private ObjectMapper json;
    @Autowired
    private AccountRepository accounts;
    @Autowired
    private BuyerRepository buyers;
    @Autowired
    private SellerRepository sellers;
    @Autowired
    private TokenAbilityProvider tokenAbilityProvider;

    @BeforeEach
    void configureHttpClient() {
        http = new TestRestTemplate(new RestTemplateBuilder()
                .rootUri("http://localhost:" + port)
                .requestFactory(() -> new JdkClientHttpRequestFactory()));
    }

    @Test
    void accountPageFiltersByKeywordAndStatusAndMasksPhone() throws Exception {
        // Arrange
        JsonNode buyer = registerBuyer("w1_account_page", "13910000001");
        String token = login("w1_account_page", PASSWORD).path("token").asText();

        // Act
        JsonNode result = success(request(HttpMethod.GET,
                "/api/accounts/page?keyword=w1_account_page&status=1&page=1&size=1", token, null));

        // Assert
        assertEquals(1, result.path("total").asLong());
        assertEquals(1, result.path("page").asInt());
        assertEquals(1, result.path("size").asInt());
        assertEquals(1, result.path("list").size());
        JsonNode account = result.path("list").get(0);
        assertEquals(buyer.path("accountId"), account.path("accountId"));
        assertEquals("139****0001", account.path("phone").asText());
        assertFalse(account.has("passwordHash"));
        expectError(request(HttpMethod.GET, "/api/accounts/page?size=0", token, null), 400, 400);
        expectError(request(HttpMethod.GET, "/api/accounts/page?page=invalid", token, null), 400, 400);
        expectError(request(HttpMethod.GET, "/api/accounts/page?status=2", token, null), 400, 1008);
    }

    @Test
    void accountOwnerCanChangePasswordAndSwitchStatus() throws Exception {
        // Arrange
        JsonNode buyer = registerBuyer("w1_account_write", "13910000002");
        JsonNode other = registerBuyer("w1_other_account", "13910000003");
        String token = login("w1_account_write", PASSWORD).path("token").asText();
        String accountPath = "/api/accounts/" + buyer.path("accountId").asLong();
        String otherPath = "/api/accounts/" + other.path("accountId").asLong();
        Map<String, String> newPassword = Map.of("oldPassword", PASSWORD, "newPassword", "new-password");

        // Act
        expectError(request(HttpMethod.PUT, otherPath + "/password", token, newPassword), 400, 1011);
        expectError(request(HttpMethod.PUT, otherPath + "/status", token, Map.of("status", 0)), 400, 1010);
        expectError(request(HttpMethod.PUT, accountPath + "/password", token,
                Map.of("oldPassword", "wrong", "newPassword", "new-password")), 400, 1005);
        expectError(request(HttpMethod.PUT, accountPath + "/status", token, Map.of("status", 2)), 400, 1008);
        success(request(HttpMethod.PUT, accountPath + "/password", token, newPassword));

        // Assert
        expectError(request(HttpMethod.POST, "/api/accounts/login", null,
                Map.of("account", "w1_account_write", "password", PASSWORD)), 401, 1002);
        JsonNode newLogin = login("w1_account_write", "new-password");
        assertEquals(buyer.path("accountId"), newLogin.path("accountId"));
        String newToken = newLogin.path("token").asText();
        success(request(HttpMethod.PUT, accountPath + "/status", newToken, Map.of("status", 0)));
        assertEquals(0, success(request(HttpMethod.GET, accountPath, newToken, null)).path("status").asInt(-1));
        expectError(request(HttpMethod.POST, "/api/accounts/login", null,
                Map.of("account", "w1_account_write", "password", "new-password")), 403, 1003);
        success(request(HttpMethod.PUT, accountPath + "/status", newToken, Map.of("status", 1)));
        assertEquals(buyer.path("accountId"), login("w1_account_write", "new-password").path("accountId"));
    }

    @Test
    void createAccountCreatesBuyerProfileAndLoginSignsBuyerId() throws Exception {
        // Arrange
        success(registerSeller("w1_create_buyer_caller", "13910000011", "CallerShop"));
        String token = login("w1_create_buyer_caller", PASSWORD).path("token").asText();
        String account = "w1_create_buyer";
        Map<String, String> body = Map.of("account", account, "password", PASSWORD, "name", "新买家",
                "phone", "13910000012", "role", "BUYER");

        // Act
        JsonNode created = success(request(HttpMethod.POST, "/api/accounts/create", token, body));
        long accountId = created.path("accountId").asLong();
        long buyerId = buyers.findByAccountId(accountId).orElseThrow().getId();
        JsonNode login = login(account, PASSWORD);
        UserContext claims = tokenAbilityProvider.getDefault().parse(login.path("token").asText());

        // Assert
        assertNotEquals(accountId, buyerId);
        assertEquals("BUYER", created.path("role").asText());
        assertEquals(UserStatusEnum.ENABLED.getCode(), created.path("status").asInt());
        assertTrue(sellers.findByAccountId(accountId).isEmpty());
        assertEquals(accountId, login.path("accountId").asLong());
        assertEquals(buyerId, login.path("userId").asLong());
        assertEquals(new UserContext(accountId, buyerId, "BUYER", "新买家"), claims);
    }

    @Test
    void createAccountCreatesSellerProfileAndLoginSignsSellerId() throws Exception {
        // Arrange
        registerBuyer("w1_create_seller_caller", "13910000013");
        String token = login("w1_create_seller_caller", PASSWORD).path("token").asText();
        String account = "w1_create_seller";
        Map<String, String> body = Map.of("account", account, "password", PASSWORD, "name", "新卖家",
                "phone", "13910000014", "role", "SELLER", "shopName", "NewSellerShop");

        // Act
        JsonNode created = success(request(HttpMethod.POST, "/api/accounts/create", token, body));
        long accountId = created.path("accountId").asLong();
        JsonNode login = login(account, PASSWORD);
        String sellerToken = login.path("token").asText();
        UserContext claims = tokenAbilityProvider.getDefault().parse(sellerToken);
        JsonNode seller = success(request(HttpMethod.GET, "/api/sellers/account/" + accountId,
                sellerToken, null));

        // Assert
        long sellerId = seller.path("sellerId").asLong();
        assertNotEquals(accountId, sellerId);
        assertEquals("SELLER", created.path("role").asText());
        assertTrue(buyers.findByAccountId(accountId).isEmpty());
        assertEquals("NewSellerShop", seller.path("shopName").asText());
        assertEquals(accountId, seller.path("accountId").asLong());
        assertEquals(accountId, login.path("accountId").asLong());
        assertEquals(sellerId, login.path("userId").asLong());
        assertEquals(new UserContext(accountId, sellerId, "SELLER", "新卖家"), claims);
    }

    @Test
    void createSellerAccountValidatesShopNameAndRollsBackOnProfileFailure() throws Exception {
        // Arrange
        registerBuyer("w1_create_rollback_caller", "13910000015");
        String token = login("w1_create_rollback_caller", PASSWORD).path("token").asText();
        String account = "w1_create_rollback";
        String phone = "13910000016";

        // Act
        ResponseEntity<String> missingShop = request(HttpMethod.POST, "/api/accounts/create", token,
                Map.of("account", account, "password", PASSWORD, "name", account, "phone", phone, "role", "SELLER"));
        ResponseEntity<String> failed = request(HttpMethod.POST, "/api/accounts/create", token,
                Map.of("account", account, "password", PASSWORD, "name", account, "phone", phone, "role", "SELLER",
                        "shopName", "x".repeat(129)));

        // Assert
        expectError(missingShop, 400, UserServiceErrorCode.PARAM_ERROR.getCode());
        expectError(failed, 500, UserServiceErrorCode.INTERNAL_ERROR.getCode());
        assertTrue(accounts.findByAccount(account).isEmpty());
        JsonNode retried = success(request(HttpMethod.POST, "/api/accounts/create", token,
                Map.of("account", account, "password", PASSWORD, "name", account, "phone", phone, "role", "SELLER",
                        "shopName", "CreatedAfterRetry")));
        assertEquals("CreatedAfterRetry", sellers.findByAccountId(retried.path("accountId").asLong())
                .orElseThrow().getSellerInfo().getShopName());
    }

    @Test
    void buyerPageReflectsProfileAndStatusChanges() throws Exception {
        // Arrange
        JsonNode buyer = registerBuyer("w1_buyer_page", "13910000004");
        String token = login("w1_buyer_page", PASSWORD).path("token").asText();
        String buyerPath = "/api/buyers/" + buyer.path("buyerId").asLong();

        // Act
        JsonNode updated = success(request(HttpMethod.PUT, buyerPath, token,
                Map.of("name", "UpdatedBuyerW1", "cooperationStatus", 2)));
        success(request(HttpMethod.PUT, buyerPath + "/status", token, Map.of("status", 0)));
        JsonNode matching = success(request(HttpMethod.GET, "/api/buyers/page?keyword=UpdatedBuyerW1&status=0",
                token, null));
        JsonNode empty = success(request(HttpMethod.GET, "/api/buyers/page?keyword=13910000004&status=1",
                token, null));

        // Assert
        assertEquals(2, updated.path("cooperationStatus").asInt());
        assertEquals(1, matching.path("total").asLong());
        JsonNode saved = matching.path("list").get(0);
        assertEquals(buyer.path("buyerId"), saved.path("buyerId"));
        assertEquals(buyer.path("accountId"), saved.path("accountId"));
        assertEquals("139****0004", saved.path("phone").asText());
        assertEquals(0, empty.path("total").asLong());
        assertTrue(empty.path("list").isArray());
        assertEquals(0, empty.path("list").size());
    }

    @Test
    void sellerCanRegisterLoginQueryUpdateAndSwitchStatus() throws Exception {
        // Arrange
        String account = "w1_seller";
        String phone = "13910000005";
        JsonNode seller = success(registerSeller(account, phone, "OriginalShopW1"));
        String sellerPath = "/api/sellers/" + seller.path("sellerId").asLong();
        JsonNode login = login(account, PASSWORD);
        String token = login.path("token").asText();

        // Act
        JsonNode detail = success(request(HttpMethod.GET, sellerPath, token, null));
        JsonNode accountDetail = success(request(HttpMethod.GET,
                "/api/sellers/account/" + seller.path("accountId").asLong(), token, null));
        JsonNode updated = success(request(HttpMethod.PUT, sellerPath, token, Map.of("shopName", "NewShopW1")));
        success(request(HttpMethod.PUT, sellerPath + "/status", token, Map.of("status", 0)));
        JsonNode page = success(request(HttpMethod.GET, "/api/sellers/page?keyword=NewShopW1&status=0",
                token, null));

        // Assert
        assertEquals("SELLER", login.path("role").asText());
        assertEquals(seller.path("accountId"), login.path("accountId"));
        assertEquals("OriginalShopW1", detail.path("shopName").asText());
        assertEquals(seller.path("sellerId"), accountDetail.path("sellerId"));
        assertEquals(seller.path("accountId"), accountDetail.path("accountId"));
        assertEquals("139****0005", detail.path("phone").asText());
        assertEquals("NewShopW1", updated.path("shopName").asText());
        assertEquals(account, updated.path("name").asText());
        assertEquals(1, page.path("total").asLong());
        JsonNode saved = page.path("list").get(0);
        assertEquals(seller.path("sellerId"), saved.path("sellerId"));
        assertEquals("139****0005", saved.path("phone").asText());
        assertEquals(0, saved.path("status").asInt(-1));
        expectError(request(HttpMethod.GET, sellerPath, null, null), 401, 401);
        expectError(request(HttpMethod.GET, "/api/sellers/9223372036854775807", token, null), 404, 3001);
        expectError(request(HttpMethod.PUT, sellerPath + "/status", token, Map.of("status", 2)), 400, 1008);
        expectError(registerSeller(" " + account + " ", "13910000006", "DuplicateShopW1"), 409, 1001);
        expectError(registerSeller("w1_duplicate_phone", phone, "DuplicateShopW1"), 409, 1012);
    }

    @Test
    void sellerInsertFailureRollsBackAccountAndAllowsRetry() throws Exception {
        // Arrange
        String account = "w1_rollback_seller";
        String phone = "13910000007";

        // Act
        ResponseEntity<String> failed = registerSeller(account, phone, "x".repeat(129));

        // Assert
        expectError(failed, 500, 500);
        expectError(request(HttpMethod.POST, "/api/accounts/login", null,
                Map.of("account", account, "password", PASSWORD)), 401, 1002);
        JsonNode retried = success(registerSeller(account, phone, "RollbackRetryW1"));
        JsonNode login = login(account, PASSWORD);
        assertEquals(retried.path("accountId"), login.path("accountId"));
        JsonNode page = success(request(HttpMethod.GET, "/api/sellers/page?keyword=" + phone,
                login.path("token").asText(), null));
        assertEquals(1, page.path("total").asLong());
        assertEquals(retried.path("sellerId"), page.path("list").get(0).path("sellerId"));
    }

    @Test
    void accountStatusAndPasswordWritesRejectStaleVersions() throws Exception {
        // Arrange
        JsonNode buyer = registerBuyer("w1_account_version", "13910000008");
        long accountId = buyer.path("accountId").asLong();
        Integer version = accounts.findById(accountId).orElseThrow().getVersion();

        // Act
        int winner = accounts.updateStatus(accountId, UserStatusEnum.DISABLED, version);
        int stalePassword = accounts.updatePassword(accountId, "stale-hash", version);
        int staleStatus = accounts.updateStatus(accountId, UserStatusEnum.ENABLED, version);

        // Assert
        assertEquals(1, winner);
        assertEquals(0, stalePassword);
        assertEquals(0, staleStatus);
        var stored = accounts.findById(accountId).orElseThrow();
        assertEquals(version + 1, stored.getVersion());
        assertEquals(UserStatusEnum.DISABLED, stored.getAccountInfo().getStatus());
        assertTrue(stored.getAccountInfo().getPassword().getHash().startsWith("$2"));
    }

    @Test
    void buyerAndSellerProfileWritesRejectAnInterveningStatusChange() throws Exception {
        // Arrange
        JsonNode buyer = registerBuyer("w1_buyer_version", "13910000009");
        JsonNode seller = success(registerSeller("w1_seller_version", "13910000010", "OriginalShop"));
        long buyerId = buyer.path("buyerId").asLong();
        long sellerId = seller.path("sellerId").asLong();

        // Act
        BizException buyerConflict = assertThrows(BizException.class, () -> buyers.update(buyerId, snapshot -> {
            assertEquals(1, buyers.updateStatus(buyerId, UserStatusEnum.DISABLED, snapshot.getVersion()));
            snapshot.getBuyerInfo().setName("StaleBuyerName");
        }));
        BizException sellerConflict = assertThrows(BizException.class, () -> sellers.update(sellerId, snapshot -> {
            assertEquals(1, sellers.updateStatus(sellerId, UserStatusEnum.DISABLED, snapshot.getVersion()));
            snapshot.getSellerInfo().setShopName("StaleShopName");
        }));

        // Assert
        assertEquals(UserServiceErrorCode.CONFLICT.getCode(), buyerConflict.getCode());
        assertEquals(UserServiceErrorCode.CONFLICT.getCode(), sellerConflict.getCode());
        var storedBuyer = buyers.findById(buyerId).orElseThrow();
        var storedSeller = sellers.findById(sellerId).orElseThrow();
        assertEquals("w1_buyer_version", storedBuyer.getBuyerInfo().getName());
        assertEquals("OriginalShop", storedSeller.getSellerInfo().getShopName());
        assertEquals(UserStatusEnum.DISABLED, storedBuyer.getBuyerInfo().getStatus());
        assertEquals(UserStatusEnum.DISABLED, storedSeller.getSellerInfo().getStatus());
        assertEquals(1, storedBuyer.getVersion());
        assertEquals(1, storedSeller.getVersion());
        buyers.update(buyerId, profile -> profile.getBuyerInfo().setName("w1_buyer_version"));
        sellers.update(sellerId, profile -> profile.getSellerInfo().setShopName("OriginalShop"));
        assertEquals(1, buyers.findById(buyerId).orElseThrow().getVersion());
        assertEquals(1, sellers.findById(sellerId).orElseThrow().getVersion());
    }

    private ResponseEntity<String> registerSeller(String account, String phone, String shopName) {
        return request(HttpMethod.POST, "/api/sellers/register", null,
                Map.of("account", account, "password", PASSWORD, "name", account, "phone", phone, "shopName", shopName));
    }

    private void expectError(ResponseEntity<String> response, int status, int code) throws Exception {
        assertEquals(status, response.getStatusCode().value(), response.getBody());
        assertEquals(code, json.readTree(response.getBody()).path("code").asInt(-1));
    }

    private JsonNode registerBuyer(String account, String phone) throws Exception {
        return success(request(HttpMethod.POST, "/api/buyers/register", null,
                Map.of("account", account, "password", PASSWORD, "name", account, "phone", phone)));
    }

    private JsonNode login(String account, String password) throws Exception {
        JsonNode result = success(request(HttpMethod.POST, "/api/accounts/login", null,
                Map.of("account", account, "password", password)));
        assertFalse(result.path("token").asText().isBlank());
        return result;
    }

    private JsonNode success(ResponseEntity<String> response) throws Exception {
        JsonNode body = json.readTree(response.getBody());
        assertEquals(200, response.getStatusCode().value(), response.getBody());
        assertEquals(0, body.path("code").asInt(-1));
        return body.path("data");
    }

    private ResponseEntity<String> request(HttpMethod method, String path, String token, Object body) {
        HttpHeaders headers = new HttpHeaders();
        if (token != null) {
            headers.setBearerAuth(token);
        }
        return http.exchange(path, method, new HttpEntity<>(body, headers), String.class);
    }
}
