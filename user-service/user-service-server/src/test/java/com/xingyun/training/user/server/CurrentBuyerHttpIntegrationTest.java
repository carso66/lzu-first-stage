package com.xingyun.training.user.server;

import com.fasterxml.jackson.databind.JsonNode;
import com.xingyun.training.user.common.domain.constants.AuthConstants;
import com.xingyun.training.user.common.domain.constants.UserApiConstants;
import com.xingyun.training.user.common.enums.account.UserStatusEnum;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.common.util.ResponseUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 当前有效买家真实 HTTP 闭环：注册、登录、Token 拦截、查询、仓储、转换均不 Mock。
 * 专用 H2 内存库与随机端口隔离，不使用运行中服务的数据库或已有端口。
 * 测试侧 JDBC 仅用于布置禁用、缺失等场景，不是生产代码跨层访问数据库的范例。
 */
@ActiveProfiles("local")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:w3_current_buyer_http_test;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE",
        "spring.cloud.nacos.discovery.enabled=false",
        "spring.cloud.nacos.config.enabled=false"
})
class CurrentBuyerHttpIntegrationTest {

    /** 避免不同注册使用相同账号或手机号，不依赖测试执行顺序。 */
    private static final AtomicInteger SEQUENCE = new AtomicInteger();
    /** 仅测试使用的注册密码，不进入生产配置。 */
    private static final String PASSWORD = "123456";
    /** 当前买家查询成功时 BuyerResponse 应返回的全部字段（手机号脱敏）。 */
    private static final Set<String> BUYER_FIELDS =
            Set.of("accountId", "buyerId", "name", "phone", "status", "cooperationStatus");

    /** 真实随机端口 HTTP 客户端。 */
    @Autowired
    private TestRestTemplate http;
    /** 仅连接本类专用 H2 库，用于布置和核对数据库状态。 */
    @Autowired
    private JdbcTemplate jdbc;

    /** 每个测试都通过真实注册和登录生成自己的身份，互不共享 Token。 */
    private Identity buyer;
    private Identity seller;

    /** 先创建买家再创建卖家，便于覆盖“登录买家不能冒用卖家身份”的反向场景。 */
    @BeforeEach
    void setUp() {
        // 只清理本类专用测试库中的数据；不会重置用户服务的其他环境。
        jdbc.update("DELETE FROM seller");
        jdbc.update("DELETE FROM buyer");
        jdbc.update("DELETE FROM account");
        buyer = registerAndLogin(false);
        seller = registerAndLogin(true);
    }

    /** 成功返回真实买家身份，沿用 BuyerResponse 字段且 GET 不写入任何账号或买家数据。 */
    @Test
    void returnsRealBuyerIdentityWithoutWritingData() {
        var before = snapshot();

        ResponseEntity<JsonNode> response = get(UserApiConstants.BUYER_CURRENT, buyer.token());

        JsonNode data = assertSuccess(response);
        assertEquals(Set.of("code", "message", "data"), fields(response.getBody()));
        assertEquals(BUYER_FIELDS, fields(data));
        assertEquals(buyer.accountId(), data.path("accountId").asLong());
        assertEquals(buyer.profileId(), data.path("buyerId").asLong());
        assertEquals("当前买家测试", data.path("name").asText());
        assertEquals(1, data.path("status").asInt());
        assertEquals(1, data.path("cooperationStatus").asInt());
        assertTrue(data.path("phone").asText().contains("*"), "手机号必须脱敏");
        assertEquals(before, snapshot());
    }

    /** 缺失、空、非 Bearer 或格式无效的凭证均拒绝，不能因 internal 路径而放行。 */
    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "Basic invalid", "Bearer ", "Bearer not-a-jwt"})
    void rejectsMissingOrInvalidAuthorization(String authorization) {
        HttpHeaders headers = new HttpHeaders();
        if (authorization != null) {
            headers.set(AuthConstants.TOKEN_HEADER, authorization);
        }
        var before = snapshot();

        ResponseEntity<JsonNode> response = http.exchange(UserApiConstants.BUYER_CURRENT,
                HttpMethod.GET, new HttpEntity<Void>(headers), JsonNode.class);

        assertError(response, 401, UserServiceErrorCode.UNAUTHORIZED);
        assertEquals(before, snapshot());
    }

    /** 卖家即使已经登录，也不是当前有效买家。 */
    @Test
    void rejectsLoggedInSeller() {
        assertCurrentError(seller.token(), UserServiceErrorCode.FORBIDDEN);
    }

    /** 登录后禁用账号，旧 Token 仍能解析，但实时状态必须拒绝。 */
    @Test
    void rejectsOldTokenAfterAccountIsDisabled() {
        assertEquals(1, jdbc.update("UPDATE account SET status = ? WHERE id = ?",
                UserStatusEnum.DISABLED.getCode(), buyer.accountId()));

        assertCurrentError(buyer.token(), UserServiceErrorCode.FORBIDDEN);
    }

    /** 账号仍启用而买家档案被禁用，也必须拒绝。 */
    @Test
    void rejectsOldTokenAfterBuyerIsDisabled() {
        assertEquals(1, jdbc.update("UPDATE buyer SET status = ? WHERE id = ?",
                UserStatusEnum.DISABLED.getCode(), buyer.profileId()));

        assertCurrentError(buyer.token(), UserServiceErrorCode.FORBIDDEN);
    }

    /** 先前拒绝不是缓存结果；账号重新启用后，同一个未过期 Token 可以重新查询。 */
    @Test
    void reloadsAccountStateAfterItIsReenabled() {
        jdbc.update("UPDATE account SET status = 0 WHERE id = ?", buyer.accountId());
        assertCurrentError(buyer.token(), UserServiceErrorCode.FORBIDDEN);

        jdbc.update("UPDATE account SET status = 1 WHERE id = ?", buyer.accountId());

        assertBuyerIdentity(get(UserApiConstants.BUYER_CURRENT, buyer.token()), buyer);
    }

    /** 买家档案重新启用后也应重新读取，而不是永久缓存先前的拒绝。 */
    @Test
    void reloadsBuyerStateAfterItIsReenabled() {
        jdbc.update("UPDATE buyer SET status = 0 WHERE id = ?", buyer.profileId());
        assertCurrentError(buyer.token(), UserServiceErrorCode.FORBIDDEN);

        jdbc.update("UPDATE buyer SET status = 1 WHERE id = ?", buyer.profileId());

        assertBuyerIdentity(get(UserApiConstants.BUYER_CURRENT, buyer.token()), buyer);
    }

    /** 真实角色已变为 SELLER，不能继续信任 Token 中的 BUYER 快照。 */
    @Test
    void rejectsOldBuyerTokenAfterRealRoleChanges() {
        jdbc.update("UPDATE account SET role = 'SELLER' WHERE id = ?", buyer.accountId());

        assertCurrentError(buyer.token(), UserServiceErrorCode.FORBIDDEN);
    }

    /** 账号存在但买家档案已删除时，当前身份接口统一 403，原详情仍保持 404。 */
    @Test
    void rejectsMissingBuyerButPreservesLegacyDetailNotFound() {
        assertEquals(1, jdbc.update("DELETE FROM buyer WHERE id = ?", buyer.profileId()));

        assertCurrentError(buyer.token(), UserServiceErrorCode.FORBIDDEN);
        assertError(get(UserApiConstants.BUYER_BASE + "/" + buyer.profileId(), buyer.token()),
                404, UserServiceErrorCode.BUYER_NOT_FOUND);
    }

    /** 账号已删除但档案和旧 Token 仍存在时，不能只靠档案认定有效。 */
    @Test
    void rejectsMissingAccountButPreservesLegacyDetailNotFound() {
        assertEquals(1, jdbc.update("DELETE FROM account WHERE id = ?", buyer.accountId()));

        assertCurrentError(buyer.token(), UserServiceErrorCode.FORBIDDEN);
        assertError(get(UserApiConstants.ACCOUNT_BASE + "/" + buyer.accountId(), buyer.token()),
                404, UserServiceErrorCode.ACCOUNT_NOT_FOUND);
    }

    /** 买家档案改挂到其他账号后，原账号不能取回该档案冒充归属。 */
    @Test
    void rejectsBuyerNoLongerLinkedToLoginAccount() {
        jdbc.update("UPDATE buyer SET account_id = ? WHERE id = ?",
                seller.accountId(), buyer.profileId());

        assertCurrentError(buyer.token(), UserServiceErrorCode.FORBIDDEN);
    }

    /** 额外账号/买家参数不能改变身份来源，即使参数无效或试图指定别人。 */
    @ParameterizedTest
    @ValueSource(strings = {"?accountId=999999&buyerId=999999", "?accountId=abc&buyerId=-1"})
    void ignoresClientIdentityParameters(String query) {
        ResponseEntity<JsonNode> response = get(UserApiConstants.BUYER_CURRENT + query, buyer.token());

        assertBuyerIdentity(response, buyer);
    }

    /** 卖家不能通过指定有效买家的编号绕过买家资格检查。 */
    @Test
    void sellerCannotImpersonateBuyerUsingQueryParameters() {
        String path = UserApiConstants.BUYER_CURRENT + "?accountId=" + buyer.accountId()
                + "&buyerId=" + buyer.profileId();

        assertError(get(path, seller.token()), 403, UserServiceErrorCode.FORBIDDEN);
    }

    /** 同一服务连续处理不同买家和失败请求时，不应复用上一请求的身份。 */
    @Test
    void keepsIdentitiesSeparateAcrossRequests() {
        Identity another = registerAndLogin(false);

        assertBuyerIdentity(get(UserApiConstants.BUYER_CURRENT, buyer.token()), buyer);
        assertBuyerIdentity(get(UserApiConstants.BUYER_CURRENT, another.token()), another);
        assertCurrentError(seller.token(), UserServiceErrorCode.FORBIDDEN);
        assertCurrentError(null, UserServiceErrorCode.UNAUTHORIZED);
        assertBuyerIdentity(get(UserApiConstants.BUYER_CURRENT, buyer.token()), buyer);
    }

    /** 内部路径纳入鉴权后，原 /api 详情的无 Token 拒绝规则仍保持。 */
    @Test
    void preservesAuthenticationOnExistingApiPaths() {
        assertError(get(UserApiConstants.BUYER_BASE + "/" + buyer.profileId(), null),
                401, UserServiceErrorCode.UNAUTHORIZED);
        assertError(get(UserApiConstants.ACCOUNT_BASE + "/" + buyer.accountId(), null),
                401, UserServiceErrorCode.UNAUTHORIZED);
    }

    /** 新内部接口不应改变原买家详情和分页的成功响应。 */
    @Test
    void preservesExistingBuyerDetailAndPage() {
        JsonNode detail = assertSuccess(get(UserApiConstants.BUYER_BASE + "/" + buyer.profileId(),
                buyer.token()));
        JsonNode page = assertSuccess(get(UserApiConstants.BUYER_PAGE, buyer.token()));

        assertEquals(buyer.profileId(), detail.path("buyerId").asLong());
        assertTrue(detail.has("name"));
        assertTrue(detail.has("phone"));
        assertTrue(detail.has("cooperationStatus"));
        assertEquals(1L, page.path("total").asLong());
        assertEquals(buyer.profileId(), page.path("list").get(0).path("buyerId").asLong());
    }

    /** Swagger 文档保持可读取，新路径有规范分组、无身份编号入参且继承 Bearer 安全要求。 */
    @Test
    void documentsCurrentBuyerRouteAndBuyerResponseSchema() {
        ResponseEntity<JsonNode> response = http.getForEntity("/v3/api-docs", JsonNode.class);

        assertEquals(200, response.getStatusCode().value());
        JsonNode document = response.getBody();
        assertNotNull(document);
        JsonNode operation = document.path("paths").path(UserApiConstants.BUYER_CURRENT).path("get");
        assertFalse(operation.isMissingNode());
        assertEquals("查询当前有效买家", operation.path("summary").asText());
        assertEquals("买家内部接口", operation.path("tags").get(0).asText());
        assertEquals(0, operation.path("parameters").size());
        JsonNode security = operation.has("security") ? operation.path("security") : document.path("security");
        assertTrue(security.isArray() && !security.isEmpty());
        assertTrue(security.get(0).has(AuthConstants.OPENAPI_SECURITY_SCHEME_NAME));
        JsonNode schema = document.path("components").path("schemas").path("BuyerResponse");
        assertEquals(BUYER_FIELDS, fields(schema.path("properties")));
    }

    /** 通过原免鉴权注册和登录接口生成身份，顺便覆盖白名单回归。 */
    private Identity registerAndLogin(boolean asSeller) {
        int sequence = SEQUENCE.incrementAndGet();
        String accountName = "current" + (asSeller ? "seller" : "buyer") + sequence;
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("account", accountName);
        request.put("password", PASSWORD);
        request.put("name", asSeller ? "当前卖家测试" : "当前买家测试");
        request.put("phone", "138" + String.format("%08d", sequence));
        if (asSeller) {
            request.put("shopName", "当前卖家测试店");
        }
        String registerPath = asSeller ? UserApiConstants.SELLER_REGISTER : UserApiConstants.BUYER_REGISTER;
        JsonNode registered = assertSuccess(http.postForEntity(registerPath, request, JsonNode.class));
        JsonNode loggedIn = assertSuccess(http.postForEntity(UserApiConstants.ACCOUNT_LOGIN,
                Map.of("account", accountName, "password", PASSWORD), JsonNode.class));
        String token = loggedIn.path("token").asText();
        assertFalse(token.isBlank());
        long accountId = registered.path("accountId").asLong();
        assertTrue(accountId > 0);
        assertEquals(accountId, loggedIn.path("accountId").asLong());
        return new Identity(accountId, registered.path(asSeller ? "sellerId" : "buyerId").asLong(), token);
    }

    /** 使用原 Bearer Token 发起 GET，不缓存或伪造登录上下文。 */
    private ResponseEntity<JsonNode> get(String path, String token) {
        HttpHeaders headers = new HttpHeaders();
        if (token != null) {
            headers.setBearerAuth(token);
        }
        return http.exchange(path, HttpMethod.GET, new HttpEntity<Void>(headers), JsonNode.class);
    }

    /** 精确核对 HTTP 成功和统一响应，再返回 data 方便场景断言。 */
    private JsonNode assertSuccess(ResponseEntity<JsonNode> response) {
        assertEquals(200, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals(ResponseUtil.SUCCESS_CODE, response.getBody().path("code").asInt(-1));
        assertEquals(ResponseUtil.SUCCESS_MESSAGE, response.getBody().path("message").asText());
        return response.getBody().path("data");
    }

    /** 同时核对买家编号和账号编号，避免只验证 HTTP 200 掩盖身份错配。 */
    private void assertBuyerIdentity(ResponseEntity<JsonNode> response, Identity identity) {
        JsonNode data = assertSuccess(response);
        assertEquals(identity.accountId(), data.path("accountId").asLong());
        assertEquals(identity.profileId(), data.path("buyerId").asLong());
    }

    /** 精确核对 HTTP、业务码和无 data，不能把任意失败都算通过。 */
    private void assertError(ResponseEntity<JsonNode> response, int status, UserServiceErrorCode error) {
        assertEquals(status, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals(error.getCode(), response.getBody().path("code").asInt(-1));
        assertEquals(error.getMessage(), response.getBody().path("message").asText());
        assertTrue(response.getBody().path("data").isNull());
    }

    /** 当前身份拒绝场景同时证明查询不修改账号和买家状态、时间及版本。 */
    private void assertCurrentError(String token, UserServiceErrorCode error) {
        var before = snapshot();
        assertError(get(UserApiConstants.BUYER_CURRENT, token), error.getCode(), error);
        assertEquals(before, snapshot());
    }

    /** 不读取密码等敏感字段，记录本用例必须保持不变的身份与状态信息。 */
    private Map<String, List<Map<String, Object>>> snapshot() {
        return Map.of(
                "account", jdbc.queryForList("SELECT id, status, role, updated_at, version FROM account ORDER BY id"),
                "buyer", jdbc.queryForList("SELECT id, account_id, status, updated_at, version FROM buyer ORDER BY id")
        );
    }

    /** 获取实际 JSON 字段名，便于证明响应结构而不是只检查某个字段存在。 */
    private Set<String> fields(JsonNode node) {
        Set<String> result = new HashSet<>();
        node.fieldNames().forEachRemaining(result::add);
        return result;
    }

    /** 仅在测试里保存真实注册身份；profileId 对买家是 buyerId，对卖家是 sellerId。 */
    private record Identity(long accountId, long profileId, String token) {
    }
}
