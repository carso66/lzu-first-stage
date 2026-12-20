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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 当前有效卖家真实 HTTP 闭环：注册、登录、Token 拦截、查询、仓储、转换均不 Mock。
 * 专用 H2 内存库与随机端口隔离，不使用运行中服务的数据库或 8081/8082 端口。
 * 测试侧 JDBC 仅用于构造禁用/缺失等场景，不是生产代码跨层访问数据库的范例。
 */
@ActiveProfiles("local")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:w2_current_seller_http_test;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE",
        "spring.cloud.nacos.discovery.enabled=false",
        "spring.cloud.nacos.config.enabled=false"
})
class CurrentSellerHttpIntegrationTest {

    /** 避免不同注册使用相同账号/手机号，不依赖测试执行顺序。 */
    private static final AtomicInteger SEQUENCE = new AtomicInteger();
    /** 仅测试使用的注册密码，不进入生产配置。 */
    private static final String PASSWORD = "123456";

    /** 真实随机端口 HTTP 客户端。 */
    @Autowired
    private TestRestTemplate http;
    /** 仅连接本类专用 H2 库，用于布置和核对数据库状态。 */
    @Autowired
    private JdbcTemplate jdbc;

    /** 每个测试都通过真实注册和登录生成自己的身份，互不共享 Token。 */
    private Identity buyer;
    private Identity seller;

    /** 先创建买家再创建卖家，刻意让账号主键与卖家主键错开。 */
    @BeforeEach
    void setUp() {
        // 只清理本类专用测试库中的数据；不重置用户服务已有环境。
        jdbc.update("DELETE FROM seller");
        jdbc.update("DELETE FROM buyer");
        jdbc.update("DELETE FROM account");
        buyer = registerAndLogin(false);
        seller = registerAndLogin(true);
        assertNotEquals(seller.accountId(), seller.profileId(), "测试必须保证账号编号与卖家编号不同");
    }

    /** 成功只返回两个可信编号，且 GET 不写账号或档案字段。 */
    @Test
    void returnsOnlyRealAccountAndSellerIdsWithoutWritingData() {
        // Arrange：保存读取前的关键字段、时间和版本。
        var before = snapshot();

        // Act：真实 HTTP 经拦截器、Facade、Query、DomainFacade 和仓储执行。
        ResponseEntity<JsonNode> response = get(UserApiConstants.SELLER_CURRENT, seller.token());

        // Assert：响应与已注册的真实身份相同，不夹带个人资料和 Token。
        assertIdentity(response, seller);
        assertEquals(Set.of("code", "message", "data"), fields(response.getBody()));
        assertEquals(Set.of("accountId", "sellerId"), fields(response.getBody().path("data")));
        assertEquals(before, snapshot());
    }

    /** 缺失、空、非 Bearer 或格式无效的凭证均拒绝，不能因 internal 路径而放行。 */
    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "Basic invalid", "Bearer ", "Bearer not-a-jwt"})
    void rejectsMissingOrInvalidAuthorization(String authorization) {
        // Arrange：直接设置不同请求头，确保测试经过真实 HTTP 鉴权而非本地方法。
        HttpHeaders headers = new HttpHeaders();
        if (authorization != null) {
            headers.set(AuthConstants.TOKEN_HEADER, authorization);
        }
        var before = snapshot();

        // Act：不使用有效卖家 Token。
        ResponseEntity<JsonNode> response = http.exchange(UserApiConstants.SELLER_CURRENT,
                HttpMethod.GET, new HttpEntity<Void>(headers), JsonNode.class);

        // Assert：统一 401，且没有产生身份数据或写入。
        assertError(response, 401, UserServiceErrorCode.UNAUTHORIZED);
        assertEquals(before, snapshot());
    }

    /** 买家即使已经登录，也不是当前有效卖家。 */
    @Test
    void rejectsLoggedInBuyer() {
        // Arrange / Act / Assert：使用真实买家 Token，失败后数据库不变。
        assertCurrentError(buyer.token(), UserServiceErrorCode.FORBIDDEN);
    }

    /** 登录后禁用账号，原 Token 仍能解析，但本用例必须检查最新账号状态。 */
    @Test
    void rejectsOldTokenAfterAccountIsDisabled() {
        // Arrange：登录已在 setUp 完成，现在更新专用库的真实账号状态。
        assertEquals(1, jdbc.update("UPDATE account SET status = ? WHERE id = ?",
                UserStatusEnum.DISABLED.getCode(), seller.accountId()));

        // Act / Assert：旧 Token 不等于仍有经营资格，明确返回 403。
        assertCurrentError(seller.token(), UserServiceErrorCode.FORBIDDEN);
    }

    /** 账号仍启用而卖家档案被禁用，也必须拒绝，落实负责人选择的 A。 */
    @Test
    void rejectsOldTokenAfterSellerIsDisabled() {
        // Arrange：保持账号状态不变，只禁用真实档案。
        assertEquals(1, jdbc.update("UPDATE seller SET status = ? WHERE id = ?",
                UserStatusEnum.DISABLED.getCode(), seller.profileId()));

        // Act / Assert：不能因为 Token 有效或账号启用而放行。
        assertCurrentError(seller.token(), UserServiceErrorCode.FORBIDDEN);
    }

    /** 先前拒绝不是缓存结果；账号重新启用后，同一个未过期 Token 可以重新查询。 */
    @Test
    void reloadsAccountStateAfterItIsReenabled() {
        // Arrange：禁用真实账号，旧 Token 暂时失去本用例权限。
        jdbc.update("UPDATE account SET status = 0 WHERE id = ?", seller.accountId());
        assertCurrentError(seller.token(), UserServiceErrorCode.FORBIDDEN);

        // Act：只恢复账号启用，不重新登录或更换 Token。
        jdbc.update("UPDATE account SET status = 1 WHERE id = ?", seller.accountId());

        // Assert：当前查询重新取数后成功。
        assertIdentity(get(UserApiConstants.SELLER_CURRENT, seller.token()), seller);
    }

    /** 档案重新启用后也应重新读取，而不是永久缓存先前的拒绝。 */
    @Test
    void reloadsSellerStateAfterItIsReenabled() {
        // Arrange：仅禁用卖家档案并证明当前被拒绝。
        jdbc.update("UPDATE seller SET status = 0 WHERE id = ?", seller.profileId());
        assertCurrentError(seller.token(), UserServiceErrorCode.FORBIDDEN);

        // Act：恢复档案状态，保留同一个 Token。
        jdbc.update("UPDATE seller SET status = 1 WHERE id = ?", seller.profileId());

        // Assert：不沿用上一次查询结果。
        assertIdentity(get(UserApiConstants.SELLER_CURRENT, seller.token()), seller);
    }

    /** 真实角色已变为 BUYER，不能继续信任 Token 里的 SELLER 快照。 */
    @Test
    void rejectsOldSellerTokenAfterRealRoleChanges() {
        // Arrange：只在专用测试库构造角色已变化的状态，不新增生产角色变更接口。
        jdbc.update("UPDATE account SET role = 'BUYER' WHERE id = ?", seller.accountId());

        // Act / Assert：真实账号角色优先于登录快照。
        assertCurrentError(seller.token(), UserServiceErrorCode.FORBIDDEN);
    }

    /** 账号存在但卖家档案已删除时，内部用例统一 403，旧详情仍保持 404。 */
    @Test
    void rejectsMissingSellerButPreservesLegacyDetailNotFound() {
        // Arrange：仅删除当前卖家的档案。
        assertEquals(1, jdbc.update("DELETE FROM seller WHERE id = ?", seller.profileId()));

        // Act / Assert：两种接口使用各自已约定的错误语义。
        assertCurrentError(seller.token(), UserServiceErrorCode.FORBIDDEN);
        assertError(get(UserApiConstants.SELLER_BASE + "/" + seller.profileId(), seller.token()),
                404, UserServiceErrorCode.SELLER_NOT_FOUND);
    }

    /** 账号已删除但档案和旧 Token 仍存在时，不能只靠档案认定有效。 */
    @Test
    void rejectsMissingAccountButPreservesLegacyDetailNotFound() {
        // Arrange：测试库无外键，允许构造历史档案仍在但账号缺失的边界。
        assertEquals(1, jdbc.update("DELETE FROM account WHERE id = ?", seller.accountId()));

        // Act / Assert：当前身份用例拒绝；原账号详情语义不被全局改写。
        assertCurrentError(seller.token(), UserServiceErrorCode.FORBIDDEN);
        assertError(get(UserApiConstants.ACCOUNT_BASE + "/" + seller.accountId(), seller.token()),
                404, UserServiceErrorCode.ACCOUNT_NOT_FOUND);
    }

    /** 档案改挂到其他账号后，原账号不能按 seller 主键取回它冒充归属。 */
    @Test
    void rejectsSellerNoLongerLinkedToLoginAccount() {
        // Arrange：模拟关联已改变，原账号下不再存在这份档案。
        jdbc.update("UPDATE seller SET account_id = ? WHERE id = ?", buyer.accountId(), seller.profileId());

        // Act / Assert：真实仓储必须按登录账号查询，而非按 userId 或旧卖家编号查询。
        assertCurrentError(seller.token(), UserServiceErrorCode.FORBIDDEN);
    }

    /** 额外账号/卖家参数不能改变身份来源，即使参数无效或试图指定别人。 */
    @ParameterizedTest
    @ValueSource(strings = {"?accountId=999999&sellerId=999999", "?accountId=abc&sellerId=-1"})
    void ignoresClientIdentityParameters(String query) {
        // Arrange / Act：接口不声明这些入参，额外参数不会用于身份查询。
        ResponseEntity<JsonNode> response = get(UserApiConstants.SELLER_CURRENT + query, seller.token());

        // Assert：仍然返回登录账号的真实身份，不生成新身份或接受自报归属。
        assertIdentity(response, seller);
    }

    /** 买家不能通过指定有效卖家的编号绕过卖家资格检查。 */
    @Test
    void buyerCannotImpersonateSellerUsingQueryParameters() {
        // Arrange：请求参数指向真实且有效的其他卖家。
        String path = UserApiConstants.SELLER_CURRENT + "?accountId=" + seller.accountId()
                + "&sellerId=" + seller.profileId();

        // Act / Assert：Token 身份仍是买家，不返回目标卖家的身份。
        assertError(get(path, buyer.token()), 403, UserServiceErrorCode.FORBIDDEN);
    }

    /** 同一服务连续处理不同卖家和失败请求时，不应复用上一请求的身份。 */
    @Test
    void keepsIdentitiesSeparateAcrossRequests() {
        // Arrange：在同一个专用库注册第二个卖家。
        Identity another = registerAndLogin(true);

        // Act / Assert：不同 Token 各取其身份；失败请求后原卖家仍正常。
        assertIdentity(get(UserApiConstants.SELLER_CURRENT, seller.token()), seller);
        assertIdentity(get(UserApiConstants.SELLER_CURRENT, another.token()), another);
        assertCurrentError(buyer.token(), UserServiceErrorCode.FORBIDDEN);
        assertCurrentError(null, UserServiceErrorCode.UNAUTHORIZED);
        assertIdentity(get(UserApiConstants.SELLER_CURRENT, seller.token()), seller);
    }

    /** 内部路径纳入鉴权后，原 /api 详情的无 Token 拒绝规则仍保持。 */
    @Test
    void preservesAuthenticationOnExistingApiPaths() {
        // Arrange / Act / Assert：防止 addPathPatterns 不慎替换掉原有 /api/**。
        assertError(get(UserApiConstants.SELLER_BASE + "/" + seller.profileId(), null),
                401, UserServiceErrorCode.UNAUTHORIZED);
        assertError(get(UserApiConstants.ACCOUNT_BASE + "/" + seller.accountId(), null),
                401, UserServiceErrorCode.UNAUTHORIZED);
    }

    /** 新内部接口不应改变原卖家详情和分页的成功响应。 */
    @Test
    void preservesExistingSellerDetailAndPage() {
        // Arrange / Act：使用有效卖家 Token 访问原有接口。
        JsonNode detail = assertSuccess(get(UserApiConstants.SELLER_BASE + "/" + seller.profileId(), seller.token()));
        JsonNode page = assertSuccess(get(UserApiConstants.SELLER_PAGE, seller.token()));

        // Assert：普通详情仍有资料字段，分页仍能查询到数据，不被窄响应替代。
        assertEquals(seller.profileId(), detail.path("sellerId").asLong());
        assertTrue(detail.has("name"));
        assertTrue(detail.has("phone"));
        assertTrue(detail.has("shopName"));
        assertEquals(1L, page.path("total").asLong());
        assertEquals(seller.profileId(), page.path("list").get(0).path("sellerId").asLong());
    }

    /** Swagger 文档保持可读取，新路径有规范分组、无身份编号入参且继承 Bearer 安全要求。 */
    @Test
    void documentsCurrentSellerRouteAndMinimalSchema() {
        // Arrange / Act：真实读取 OpenAPI 文档，不需要向共享环境注册服务。
        ResponseEntity<JsonNode> response = http.getForEntity("/v3/api-docs", JsonNode.class);

        // Assert：没有在 current 上关闭鉴权文档，响应模型也只有两个字段。
        assertEquals(200, response.getStatusCode().value());
        JsonNode document = response.getBody();
        assertNotNull(document);
        JsonNode operation = document.path("paths").path(UserApiConstants.SELLER_CURRENT).path("get");
        assertFalse(operation.isMissingNode());
        assertEquals("查询当前有效卖家", operation.path("summary").asText());
        assertEquals("卖家内部接口", operation.path("tags").get(0).asText());
        assertEquals(0, operation.path("parameters").size());
        JsonNode security = operation.has("security") ? operation.path("security") : document.path("security");
        assertTrue(security.isArray() && !security.isEmpty());
        assertTrue(security.get(0).has(AuthConstants.OPENAPI_SECURITY_SCHEME_NAME));
        JsonNode schema = document.path("components").path("schemas").path("CurrentSellerResponseVO");
        assertEquals(Set.of("accountId", "sellerId"), fields(schema.path("properties")));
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

    /** 同时核对两种编号，避免只验证 HTTP 200 掩盖身份错配。 */
    private void assertIdentity(ResponseEntity<JsonNode> response, Identity identity) {
        JsonNode data = assertSuccess(response);
        assertEquals(identity.accountId(), data.path("accountId").asLong());
        assertEquals(identity.profileId(), data.path("sellerId").asLong());
    }

    /** 精确核对 HTTP、业务码和无 data，不能把任意失败都算通过。 */
    private void assertError(ResponseEntity<JsonNode> response, int status, UserServiceErrorCode error) {
        assertEquals(status, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals(error.getCode(), response.getBody().path("code").asInt(-1));
        assertEquals(error.getMessage(), response.getBody().path("message").asText());
        assertTrue(response.getBody().path("data").isNull());
    }

    /** 当前身份拒绝场景同时证明查询不修改双方状态、时间和版本。 */
    private void assertCurrentError(String token, UserServiceErrorCode error) {
        var before = snapshot();
        assertError(get(UserApiConstants.SELLER_CURRENT, token), error.getCode(), error);
        assertEquals(before, snapshot());
    }

    /** 不读取密码等敏感字段，记录本用例必须保持不变的身份与状态信息。 */
    private Map<String, List<Map<String, Object>>> snapshot() {
        return Map.of(
                "account", jdbc.queryForList("SELECT id, status, role, updated_at, version FROM account ORDER BY id"),
                "seller", jdbc.queryForList("SELECT id, account_id, status, updated_at, version FROM seller ORDER BY id")
        );
    }

    /** 获取实际 JSON 字段名，证明响应精简而非仅检查想看到的字段存在。 */
    private Set<String> fields(JsonNode node) {
        Set<String> result = new HashSet<>();
        node.fieldNames().forEachRemaining(result::add);
        return result;
    }

    /** 仅在测试里保存真实注册身份；profileId 对买家是 buyerId，对卖家是 sellerId。 */
    private record Identity(long accountId, long profileId, String token) {
    }
}
