package com.xingyun.training.product.server;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import com.xingyun.training.product.application.ability.TokenAbilityProvider;
import com.xingyun.training.product.common.domain.constants.AuthConstants;
import com.xingyun.training.product.common.domain.constants.ProductApiConstants;
import com.xingyun.training.product.common.enums.product.CommonStatusEnum;
import com.xingyun.training.product.common.enums.product.ProductStatusEnum;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.account.valueobject.UserContext;
import com.xingyun.training.product.infrastructure.db.entity.CategoryPO;
import com.xingyun.training.product.infrastructure.db.entity.ProductPO;
import com.xingyun.training.product.infrastructure.db.entity.SkuPO;
import com.xingyun.training.product.infrastructure.db.mapper.AttributeTemplateMapper;
import com.xingyun.training.product.infrastructure.db.mapper.CategoryMapper;
import com.xingyun.training.product.infrastructure.db.mapper.ProductMapper;
import com.xingyun.training.product.infrastructure.db.mapper.SkuMapper;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import javax.crypto.SecretKey;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

/**
 * <p> @description W2 商品服务 PRD 主流程、异常拦截与高并发扣减端到端验收测试。
 *
 * @author : verifier
 * @date : 2026-12-17
 **/
@SpringBootTest(classes = ProductServiceApplication.class)
@AutoConfigureMockMvc
class W2ProductIntegrationTest {

    private static final long VALID_SELLER_ACCOUNT_ID = 1001L;
    private static final long DISABLED_SELLER_ACCOUNT_ID = 1002L;
    private static final long MISMATCH_SELLER_ACCOUNT_ID = 1003L;
    private static final long MISSING_SELLER_ACCOUNT_ID = 1004L;
    private static final long BUYER_ACCOUNT_ID = 1005L;
    private static final long OPERATOR_ACCOUNT_ID = 2001L;

    private static HttpServer userServiceMockServer;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private TokenAbilityProvider tokenAbilityProvider;

    @Autowired
    private CategoryMapper categoryMapper;

    @Autowired
    private AttributeTemplateMapper attributeTemplateMapper;

    @Autowired
    private ProductMapper productMapper;

    @Autowired
    private SkuMapper skuMapper;

    @Value("${app.jwt.secret}")
    private String jwtSecret;

    @DynamicPropertySource
    static void startMockUserService(DynamicPropertyRegistry registry) {
        if (userServiceMockServer == null) {
            try {
                userServiceMockServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
                registerSellerRoute(VALID_SELLER_ACCOUNT_ID,
                        "{\"code\":0,\"message\":\"成功\",\"data\":{\"sellerId\":9001,\"accountId\":1001,\"status\":1}}");
                registerSellerRoute(DISABLED_SELLER_ACCOUNT_ID,
                        "{\"code\":0,\"message\":\"成功\",\"data\":{\"sellerId\":9002,\"accountId\":1002,\"status\":0}}");
                registerSellerRoute(MISMATCH_SELLER_ACCOUNT_ID,
                        "{\"code\":0,\"message\":\"成功\",\"data\":{\"sellerId\":9003,\"accountId\":9999,\"status\":1}}");
                userServiceMockServer.createContext("/api/sellers/account/" + MISSING_SELLER_ACCOUNT_ID, exchange -> {
                    exchange.sendResponseHeaders(404, -1);
                    exchange.close();
                });
                userServiceMockServer.start();
            } catch (IOException exception) {
                throw new IllegalStateException("Failed to start mock user-service HTTP server", exception);
            }
        }
        registry.add("app.user-service.url",
                () -> "http://127.0.0.1:" + userServiceMockServer.getAddress().getPort());
    }

    @AfterAll
    static void stopMockUserService() {
        if (userServiceMockServer != null) {
            userServiceMockServer.stop(0);
            userServiceMockServer = null;
        }
    }

    @BeforeEach
    void cleanDatabase() {
        skuMapper.delete(null);
        productMapper.delete(null);
        attributeTemplateMapper.delete(null);
        categoryMapper.delete(null);
    }

    /** PRD §6.1 主流程 (1-6)：三级类目 -> 属性模板 -> 发布双规格商品 -> 上架与筛选 -> 查价扣库存 -> 下架筛选。 */
    @Test
    void mainFlowEndToEnd() throws Exception {
        // Arrange
        String operatorToken = issueToken(OPERATOR_ACCOUNT_ID, "ADMIN", "operator");
        String sellerToken = issueToken(VALID_SELLER_ACCOUNT_ID, "SELLER", "valid-seller");

        // Act & Assert 1: 创建三级类目树“服装 -> 上衣 -> T恤”并验证排序与树结构
        JsonNode apparel = expectSuccess(performJson(HttpMethod.POST, ProductApiConstants.CATEGORIES, operatorToken,
                Map.of("parentId", 0L, "name", "服装", "sort", 1, "status", 1)));
        long apparelId = apparel.path("id").asLong();
        JsonNode tops = expectSuccess(performJson(HttpMethod.POST, ProductApiConstants.CATEGORIES, operatorToken,
                Map.of("parentId", apparelId, "name", "上衣", "sort", 1, "status", 1)));
        long topsId = tops.path("id").asLong();
        JsonNode pants = expectSuccess(performJson(HttpMethod.POST, ProductApiConstants.CATEGORIES, operatorToken,
                Map.of("parentId", apparelId, "name", "裤装", "sort", 2, "status", 1)));
        JsonNode tshirt = expectSuccess(performJson(HttpMethod.POST, ProductApiConstants.CATEGORIES, operatorToken,
                Map.of("parentId", topsId, "name", "T恤", "sort", 1, "status", 1)));
        long tshirtId = tshirt.path("id").asLong();

        assertEquals(0L, apparel.path("parentId").asLong());
        assertEquals(1, apparel.path("level").asInt());
        assertEquals(2, tops.path("level").asInt());
        assertEquals(3, tshirt.path("level").asInt());

        JsonNode tree = expectSuccess(performJson(HttpMethod.GET, ProductApiConstants.CATEGORY_TREE, operatorToken, null));
        assertTrue(tree.isArray());
        assertEquals(1, tree.size());
        JsonNode rootNode = tree.get(0);
        assertEquals(apparelId, rootNode.path("id").asLong());
        assertEquals(2, rootNode.path("children").size());
        assertEquals(topsId, rootNode.path("children").get(0).path("id").asLong());
        assertEquals(pants.path("id").asLong(), rootNode.path("children").get(1).path("id").asLong());
        assertEquals(1, rootNode.path("children").get(0).path("children").size());
        assertEquals(tshirtId, rootNode.path("children").get(0).path("children").get(0).path("id").asLong());

        // Act & Assert 2: 配置属性模板“颜色”“尺码”（必填规格）和“面料”（非必填）
        expectSuccess(performJson(HttpMethod.POST, ProductApiConstants.ATTRIBUTE_TEMPLATES, operatorToken,
                Map.of("categoryId", tshirtId, "name", "颜色", "options", List.of("白色", "黑色"),
                        "skuDimension", true, "required", true)));
        expectSuccess(performJson(HttpMethod.POST, ProductApiConstants.ATTRIBUTE_TEMPLATES, operatorToken,
                Map.of("categoryId", tshirtId, "name", "尺码", "options", List.of("M", "L"),
                        "skuDimension", true, "required", true)));
        expectSuccess(performJson(HttpMethod.POST, ProductApiConstants.ATTRIBUTE_TEMPLATES, operatorToken,
                Map.of("categoryId", tshirtId, "name", "面料", "options", List.of("纯棉"),
                        "skuDimension", false, "required", false)));

        JsonNode templates = expectSuccess(performJson(HttpMethod.GET,
                ProductApiConstants.ATTRIBUTE_TEMPLATES + "?categoryId=" + tshirtId, operatorToken, null));
        assertEquals(3, templates.size());
        Map<String, JsonNode> templateByName = new LinkedHashMap<>();
        for (JsonNode item : templates) {
            templateByName.put(item.path("name").asText(), item);
        }
        assertTrue(templateByName.get("颜色").path("required").asBoolean());
        assertTrue(templateByName.get("颜色").path("skuDimension").asBoolean());
        assertTrue(templateByName.get("尺码").path("required").asBoolean());
        assertTrue(templateByName.get("尺码").path("skuDimension").asBoolean());
        assertFalse(templateByName.get("面料").path("required").asBoolean());
        assertFalse(templateByName.get("面料").path("skuDimension").asBoolean());

        // Act & Assert 3: 有效卖家（sellerId != accountId）发布“纯棉短袖 T 恤”（2 个 SKU：库存 1 和 10）
        Map<String, Object> productPayload = Map.of(
                "name", "纯棉短袖 T 恤",
                "categoryId", tshirtId,
                "attributes", Map.of("颜色", "白色、黑色", "尺码", "M、L", "面料", "纯棉"),
                "skus", List.of(
                        Map.of("spec", "白色 M 码", "price", 9900L, "stock", 1),
                        Map.of("spec", "黑色 L 码", "price", 9900L, "stock", 10)
                ));
        JsonNode createdProduct = expectSuccess(performJson(HttpMethod.POST,
                ProductApiConstants.PRODUCTS, sellerToken, productPayload));
        long productId = createdProduct.path("id").asLong();
        assertEquals("DRAFT", createdProduct.path("status").asText());
        assertEquals(2, createdProduct.path("skus").size());
        assertEquals(1L, productMapper.selectCount(null));
        assertEquals(2L, skuMapper.selectCount(null));

        long whiteSkuId = createdProduct.path("skus").get(0).path("id").asLong();
        long blackSkuId = createdProduct.path("skus").get(1).path("id").asLong();

        // Act & Assert 4: 上架并校验详情与分页筛选
        expectSuccess(performJson(HttpMethod.PUT, "/api/products/" + productId + "/on", sellerToken, null));

        JsonNode detail = expectSuccess(performJson(HttpMethod.GET, "/api/products/" + productId, sellerToken, null));
        assertEquals("ON", detail.path("status").asText());
        assertEquals(2, detail.path("skus").size());
        assertEquals("白色、黑色", detail.path("attributes").path("颜色").asText());

        JsonNode pageMatch = expectSuccess(performJson(HttpMethod.GET,
                ProductApiConstants.PRODUCT_PAGE + "?page=1&size=10&keyword=纯棉&status=ON&categoryId=" + tshirtId,
                sellerToken, null));
        assertEquals(1L, pageMatch.path("total").asLong());
        assertEquals(1, pageMatch.path("list").size());
        assertEquals("ON", pageMatch.path("list").get(0).path("status").asText());
        assertEquals(2, pageMatch.path("list").get(0).path("skus").size());

        JsonNode pageMiss = expectSuccess(performJson(HttpMethod.GET,
                ProductApiConstants.PRODUCT_PAGE + "?page=1&size=10&keyword=不存在的关键词",
                sellerToken, null));
        assertEquals(0L, pageMiss.path("total").asLong());
        assertEquals(0, pageMiss.path("list").size());

        // Act & Assert 5: 交易侧查询 SKU 与扣减库存（stock 1 -> 0，另一规格仍为 10）
        JsonNode skuBefore = expectSuccess(performJson(HttpMethod.GET, "/internal/skus/" + whiteSkuId, sellerToken, null));
        assertEquals(productId, skuBefore.path("productId").asLong());
        assertEquals(9900L, skuBefore.path("price").asLong());
        assertEquals(1, skuBefore.path("stock").asInt());
        assertEquals(CommonStatusEnum.ENABLED.getCode(), skuBefore.path("status").asInt());

        JsonNode deductOk = expectSuccess(performJson(HttpMethod.POST,
                "/internal/skus/" + whiteSkuId + "/deduct", sellerToken, Map.of("quantity", 1)));
        assertTrue(deductOk.asBoolean());

        JsonNode skuAfter = expectSuccess(performJson(HttpMethod.GET, "/internal/skus/" + whiteSkuId, sellerToken, null));
        assertEquals(0, skuAfter.path("stock").asInt());
        assertEquals(10, skuMapper.selectById(blackSkuId).getStock());

        // Act & Assert 6: 下架并校验状态筛选
        expectSuccess(performJson(HttpMethod.PUT, "/api/products/" + productId + "/off", sellerToken, null));

        JsonNode offPage = expectSuccess(performJson(HttpMethod.GET,
                ProductApiConstants.PRODUCT_PAGE + "?status=OFF", sellerToken, null));
        assertEquals(1L, offPage.path("total").asLong());
        assertEquals(productId, offPage.path("list").get(0).path("id").asLong());

        JsonNode onPage = expectSuccess(performJson(HttpMethod.GET,
                ProductApiConstants.PRODUCT_PAGE + "?status=ON", sellerToken, null));
        assertEquals(0L, onPage.path("total").asLong());
        assertEquals(0, onPage.path("list").size());
    }

    /** PRD §6.2 (1): 未登录或过期 Token 访问各业务/内部接口全部返回 401 且零 DB 写入。 */
    @Test
    void rejectsUnauthenticatedAndExpiredTokensWithZeroDbWrites() throws Exception {
        // Arrange
        String sellerToken = issueToken(VALID_SELLER_ACCOUNT_ID, "SELLER", "valid-seller");
        long categoryId = createCategory(sellerToken, 0L, "男装", 1);
        ProductPO product = insertProduct(categoryId, ProductStatusEnum.ON);
        SkuPO sku = insertSku(product.getId(), "标准", 5000L, 5, CommonStatusEnum.ENABLED.getCode());
        String expiredToken = issueExpiredToken(VALID_SELLER_ACCOUNT_ID, "SELLER", "expired-seller");

        long categoryCountBefore = categoryMapper.selectCount(null);
        long productCountBefore = productMapper.selectCount(null);
        long skuCountBefore = skuMapper.selectCount(null);

        // Act & Assert: 缺少 Authorization
        expectError(performJson(HttpMethod.POST, ProductApiConstants.CATEGORIES, null,
                Map.of("parentId", 0L, "name", "未登录类目")), 401, ProductServiceErrorCode.UNAUTHORIZED.getCode());
        expectError(performJson(HttpMethod.GET, ProductApiConstants.CATEGORY_TREE, null, null),
                401, ProductServiceErrorCode.UNAUTHORIZED.getCode());
        expectError(performJson(HttpMethod.POST, ProductApiConstants.PRODUCTS, null,
                Map.of("name", "未登录商品", "categoryId", categoryId,
                        "skus", List.of(Map.of("spec", "S", "price", 100L, "stock", 1)))),
                401, ProductServiceErrorCode.UNAUTHORIZED.getCode());
        expectError(performJson(HttpMethod.GET, "/internal/skus/" + sku.getId(), null, null),
                401, ProductServiceErrorCode.UNAUTHORIZED.getCode());
        expectError(performJson(HttpMethod.POST, "/internal/skus/" + sku.getId() + "/deduct", null,
                Map.of("quantity", 1)), 401, ProductServiceErrorCode.UNAUTHORIZED.getCode());

        // Act & Assert: 过期 Token
        expectError(performJson(HttpMethod.POST, ProductApiConstants.CATEGORIES, expiredToken,
                Map.of("parentId", 0L, "name", "过期类目")), 401, ProductServiceErrorCode.UNAUTHORIZED.getCode());
        expectError(performJson(HttpMethod.PUT, "/api/products/" + product.getId() + "/off", expiredToken, null),
                401, ProductServiceErrorCode.UNAUTHORIZED.getCode());
        expectError(performJson(HttpMethod.POST, "/internal/skus/" + sku.getId() + "/deduct", expiredToken,
                Map.of("quantity", 1)), 401, ProductServiceErrorCode.UNAUTHORIZED.getCode());

        // Assert: 0 DB writes
        assertEquals(categoryCountBefore, categoryMapper.selectCount(null));
        assertEquals(productCountBefore, productMapper.selectCount(null));
        assertEquals(skuCountBefore, skuMapper.selectCount(null));
        assertEquals(5, skuMapper.selectById(sku.getId()).getStock());
    }

    /** PRD §6.2 (2): 禁用卖家、非卖家、accountId 不匹配及缺失卖家返回 403 且零 DB 写入；sellerId != accountId 有效卖家可成功。 */
    @Test
    void enforcesSellerAuthorizationAndAccountOwnership() throws Exception {
        // Arrange
        String validSellerToken = issueToken(VALID_SELLER_ACCOUNT_ID, "SELLER", "valid-seller");
        String disabledSellerToken = issueToken(DISABLED_SELLER_ACCOUNT_ID, "SELLER", "disabled-seller");
        String mismatchSellerToken = issueToken(MISMATCH_SELLER_ACCOUNT_ID, "SELLER", "mismatch-seller");
        String missingSellerToken = issueToken(MISSING_SELLER_ACCOUNT_ID, "SELLER", "missing-seller");
        String buyerToken = issueToken(BUYER_ACCOUNT_ID, "BUYER", "buyer");

        long categoryId = createCategory(validSellerToken, 0L, "鞋靴", 1);
        ProductPO draftProduct = insertProduct(categoryId, ProductStatusEnum.DRAFT);
        insertSku(draftProduct.getId(), "42码", 19900L, 3, CommonStatusEnum.ENABLED.getCode());

        Map<String, Object> publishBody = Map.of(
                "name", "运动鞋",
                "categoryId", categoryId,
                "skus", List.of(Map.of("spec", "42码", "price", 19900L, "stock", 3)));

        // Act & Assert: 禁用卖家、非卖家、账号不匹配、卖家不存在全部 403，且无任何 DB 写入/状态变更
        for (String forbiddenToken : List.of(disabledSellerToken, buyerToken, mismatchSellerToken, missingSellerToken)) {
            expectError(performJson(HttpMethod.POST, ProductApiConstants.PRODUCTS, forbiddenToken, publishBody),
                    403, ProductServiceErrorCode.FORBIDDEN.getCode());
            expectError(performJson(HttpMethod.PUT, "/api/products/" + draftProduct.getId() + "/on", forbiddenToken, null),
                    403, ProductServiceErrorCode.FORBIDDEN.getCode());
            expectError(performJson(HttpMethod.PUT, "/api/products/" + draftProduct.getId() + "/off", forbiddenToken, null),
                    403, ProductServiceErrorCode.FORBIDDEN.getCode());
        }
        assertEquals(1L, productMapper.selectCount(null));
        assertEquals(1L, skuMapper.selectCount(null));
        assertEquals(ProductStatusEnum.DRAFT.name(), productMapper.selectById(draftProduct.getId()).getStatus());

        // Act & Assert: sellerId(9001) != accountId(1001) 的有效卖家发布与上下架均成功
        JsonNode created = expectSuccess(performJson(HttpMethod.POST, ProductApiConstants.PRODUCTS, validSellerToken, publishBody));
        long createdId = created.path("id").asLong();
        expectSuccess(performJson(HttpMethod.PUT, "/api/products/" + createdId + "/on", validSellerToken, null));
        assertEquals(ProductStatusEnum.ON.name(), productMapper.selectById(createdId).getStatus());
        expectSuccess(performJson(HttpMethod.PUT, "/api/products/" + createdId + "/off", validSellerToken, null));
        assertEquals(ProductStatusEnum.OFF.name(), productMapper.selectById(createdId).getStatus());
    }

    /** PRD §6.2 (3) & (4): 类目防成环(4003)、同级类目重名(4002)、同类目属性重名(409)、仅改排序保持原名成功。 */
    @Test
    void rejectsCategoryCycleAndDuplicateNamesWhileAllowingSortUpdate() throws Exception {
        // Arrange
        String token = issueToken(OPERATOR_ACCOUNT_ID, "ADMIN", "operator");
        long rootId = createCategory(token, 0L, "服装", 1);
        long childId = createCategory(token, rootId, "上衣", 1);
        long grandchildId = createCategory(token, childId, "T恤", 1);
        long siblingId = createCategory(token, rootId, "裤装", 2);

        // Act & Assert 3: 移动类目到自身或后代 -> 4003，层级和父级不变
        expectError(performJson(HttpMethod.PUT, "/api/categories/" + rootId, token,
                Map.of("parentId", rootId)), 400, ProductServiceErrorCode.CATEGORY_CYCLE.getCode());
        expectError(performJson(HttpMethod.PUT, "/api/categories/" + rootId, token,
                Map.of("parentId", grandchildId)), 400, ProductServiceErrorCode.CATEGORY_CYCLE.getCode());

        CategoryPO rootAfter = categoryMapper.selectById(rootId);
        CategoryPO childAfter = categoryMapper.selectById(childId);
        CategoryPO grandchildAfter = categoryMapper.selectById(grandchildId);
        assertEquals(0L, rootAfter.getParentId());
        assertEquals(1, rootAfter.getLevel());
        assertEquals(rootId, childAfter.getParentId());
        assertEquals(2, childAfter.getLevel());
        assertEquals(childId, grandchildAfter.getParentId());
        assertEquals(3, grandchildAfter.getLevel());

        // Act & Assert 4a: 同级类目重名 -> 4002
        expectError(performJson(HttpMethod.POST, ProductApiConstants.CATEGORIES, token,
                Map.of("parentId", rootId, "name", "上衣", "sort", 3)),
                409, ProductServiceErrorCode.CATEGORY_NAME_EXISTS.getCode());
        expectError(performJson(HttpMethod.PUT, "/api/categories/" + siblingId, token,
                Map.of("name", "上衣")),
                409, ProductServiceErrorCode.CATEGORY_NAME_EXISTS.getCode());

        // Act & Assert 4b: 同类目属性模板重名 -> 409
        expectSuccess(performJson(HttpMethod.POST, ProductApiConstants.ATTRIBUTE_TEMPLATES, token,
                Map.of("categoryId", grandchildId, "name", "颜色", "options", List.of("白色"),
                        "skuDimension", true, "required", true)));
        expectError(performJson(HttpMethod.POST, ProductApiConstants.ATTRIBUTE_TEMPLATES, token,
                Map.of("categoryId", grandchildId, "name", "颜色", "options", List.of("黑色"),
                        "skuDimension", true, "required", true)),
                409, ProductServiceErrorCode.CONFLICT.getCode());

        // Act & Assert 4c: 仅改排序并保留原名 -> 成功
        JsonNode updated = expectSuccess(performJson(HttpMethod.PUT, "/api/categories/" + siblingId, token,
                Map.of("name", "裤装", "sort", 99)));
        assertEquals("裤装", updated.path("name").asText());
        assertEquals(99, updated.path("sort").asInt());
        assertEquals(99, categoryMapper.selectById(siblingId).getSort());
    }

    /** PRD §6.2 (5): 漏传必填属性(4004)、小数价 99.5、零价、负库存、空 SKU 列表(400)，全部零落库。 */
    @Test
    void rejectsInvalidPublishPayloadsWithZeroDbWrites() throws Exception {
        // Arrange
        String token = issueToken(VALID_SELLER_ACCOUNT_ID, "SELLER", "valid-seller");
        long categoryId = createCategory(token, 0L, "卫衣", 1);
        expectSuccess(performJson(HttpMethod.POST, ProductApiConstants.ATTRIBUTE_TEMPLATES, token,
                Map.of("categoryId", categoryId, "name", "颜色", "options", List.of("灰色"),
                        "skuDimension", true, "required", true)));

        // Act & Assert: 缺少必填属性 & 空白必填属性 -> 4004
        expectError(performJson(HttpMethod.POST, ProductApiConstants.PRODUCTS, token,
                Map.of("name", "连帽卫衣", "categoryId", categoryId,
                        "attributes", Map.of(),
                        "skus", List.of(Map.of("spec", "L", "price", 12900L, "stock", 5)))),
                400, ProductServiceErrorCode.ATTRIBUTE_REQUIRED.getCode());
        expectError(performJson(HttpMethod.POST, ProductApiConstants.PRODUCTS, token,
                Map.of("name", "连帽卫衣", "categoryId", categoryId,
                        "attributes", Map.of("颜色", "   "),
                        "skus", List.of(Map.of("spec", "L", "price", 12900L, "stock", 5)))),
                400, ProductServiceErrorCode.ATTRIBUTE_REQUIRED.getCode());

        // Act & Assert: 小数价 99.5、零价 0、负库存 -1、空 skus -> HTTP 400
        String decimalPriceJson = """
                {
                  "name": "连帽卫衣",
                  "categoryId": %d,
                  "attributes": {"颜色": "灰色"},
                  "skus": [{"spec": "L", "price": 99.5, "stock": 5}]
                }
                """.formatted(categoryId);
        expectError(performRawJson(HttpMethod.POST, ProductApiConstants.PRODUCTS, token, decimalPriceJson),
                400, ProductServiceErrorCode.PARAM_ERROR.getCode());

        String zeroPriceJson = """
                {
                  "name": "连帽卫衣",
                  "categoryId": %d,
                  "attributes": {"颜色": "灰色"},
                  "skus": [{"spec": "L", "price": 0, "stock": 5}]
                }
                """.formatted(categoryId);
        expectError(performRawJson(HttpMethod.POST, ProductApiConstants.PRODUCTS, token, zeroPriceJson),
                400, ProductServiceErrorCode.PARAM_ERROR.getCode());

        String negativeStockJson = """
                {
                  "name": "连帽卫衣",
                  "categoryId": %d,
                  "attributes": {"颜色": "灰色"},
                  "skus": [{"spec": "L", "price": 9900, "stock": -1}]
                }
                """.formatted(categoryId);
        expectError(performRawJson(HttpMethod.POST, ProductApiConstants.PRODUCTS, token, negativeStockJson),
                400, ProductServiceErrorCode.PARAM_ERROR.getCode());

        String emptySkusJson = """
                {
                  "name": "连帽卫衣",
                  "categoryId": %d,
                  "attributes": {"颜色": "灰色"},
                  "skus": []
                }
                """.formatted(categoryId);
        expectError(performRawJson(HttpMethod.POST, ProductApiConstants.PRODUCTS, token, emptySkusJson),
                400, ProductServiceErrorCode.PARAM_ERROR.getCode());

        // Assert: 0 DB writes
        assertEquals(0L, productMapper.selectCount(null));
        assertEquals(0L, skuMapper.selectCount(null));
    }

    /** PRD §6.2 (6): 全部 SKU 禁用时上架被拒且保持 DRAFT；扣减不存在 SKU 返回 404/4201；扣减下架商品 SKU 返回 409/4202。 */
    @Test
    void rejectsOnShelfWithoutEnabledSkuAndRejectsMissingOrOffShelfSkuDeduct() throws Exception {
        // Arrange
        String token = issueToken(VALID_SELLER_ACCOUNT_ID, "SELLER", "valid-seller");
        long categoryId = createCategory(token, 0L, "外套", 1);

        ProductPO draftNoEnabledSku = insertProduct(categoryId, ProductStatusEnum.DRAFT);
        insertSku(draftNoEnabledSku.getId(), "停售款", 29900L, 10, CommonStatusEnum.DISABLED.getCode());

        ProductPO offShelfProduct = insertProduct(categoryId, ProductStatusEnum.OFF);
        SkuPO offShelfSku = insertSku(offShelfProduct.getId(), "下架规格", 19900L, 5, CommonStatusEnum.ENABLED.getCode());

        // Act & Assert: 无可用 SKU 上架失败且保持 DRAFT
        expectError(performJson(HttpMethod.PUT, "/api/products/" + draftNoEnabledSku.getId() + "/on", token, null),
                400, ProductServiceErrorCode.PARAM_ERROR.getCode());
        assertEquals(ProductStatusEnum.DRAFT.name(),
                productMapper.selectById(draftNoEnabledSku.getId()).getStatus());

        // Act & Assert: 扣减不存在 SKU -> 404 / 4201
        expectError(performJson(HttpMethod.POST, "/internal/skus/99999999/deduct", token, Map.of("quantity", 1)),
                404, ProductServiceErrorCode.SKU_NOT_FOUND.getCode());

        // Act & Assert: 扣减已下架商品 SKU -> 409 / 4202 且库存不变
        expectError(performJson(HttpMethod.POST, "/internal/skus/" + offShelfSku.getId() + "/deduct",
                token, Map.of("quantity", 1)),
                409, ProductServiceErrorCode.STOCK_NOT_ENOUGH.getCode());
        assertEquals(5, skuMapper.selectById(offShelfSku.getId()).getStock());
    }

    @Test
    void restoresStockForAnOffShelfProductAndDisabledSku() throws Exception {
        // Arrange
        String token = issueToken(VALID_SELLER_ACCOUNT_ID, "SELLER", "valid-seller");
        long categoryId = createCategory(token, 0L, "回补库存", 1);
        ProductPO product = insertProduct(categoryId, ProductStatusEnum.OFF);
        SkuPO sku = insertSku(product.getId(), "已禁用", 19900L, 3, CommonStatusEnum.DISABLED.getCode());
        String path = ProductApiConstants.SKU_RESTORE.replace("{skuId}", sku.getId().toString());

        // Act
        MvcResult result = performJson(HttpMethod.POST, path, token, Map.of("quantity", 2));
        SkuPO stored = skuMapper.selectById(sku.getId());

        // Assert
        assertTrue(expectSuccess(result).asBoolean());
        assertEquals(5, stored.getStock());
        assertEquals(CommonStatusEnum.DISABLED.getCode(), stored.getStatus());
        assertEquals(ProductStatusEnum.OFF.name(), productMapper.selectById(product.getId()).getStatus());
    }

    @Test
    void rejectsInvalidStockRestoreWithoutChangingPersistedStock() throws Exception {
        // Arrange
        String token = issueToken(VALID_SELLER_ACCOUNT_ID, "SELLER", "valid-seller");
        long categoryId = createCategory(token, 0L, "回补边界", 1);
        ProductPO product = insertProduct(categoryId, ProductStatusEnum.ON);
        SkuPO sku = insertSku(product.getId(), "满库存", 19900L, Integer.MAX_VALUE,
                CommonStatusEnum.ENABLED.getCode());
        String path = ProductApiConstants.SKU_RESTORE.replace("{skuId}", sku.getId().toString());
        String missingPath = ProductApiConstants.SKU_RESTORE.replace("{skuId}", "99999999");

        // Act
        MvcResult unauthenticated = performJson(HttpMethod.POST, path, null, Map.of("quantity", 1));
        MvcResult zero = performJson(HttpMethod.POST, path, token, Map.of("quantity", 0));
        MvcResult decimal = performRawJson(HttpMethod.POST, path, token, "{\"quantity\":1.5}");
        MvcResult missing = performJson(HttpMethod.POST, missingPath, token, Map.of("quantity", 1));
        MvcResult overflow = performJson(HttpMethod.POST, path, token, Map.of("quantity", 1));

        // Assert
        expectError(unauthenticated, 401, ProductServiceErrorCode.UNAUTHORIZED.getCode());
        expectError(zero, 400, ProductServiceErrorCode.PARAM_ERROR.getCode());
        expectError(decimal, 400, ProductServiceErrorCode.PARAM_ERROR.getCode());
        expectError(missing, 404, ProductServiceErrorCode.SKU_NOT_FOUND.getCode());
        expectError(overflow, 500, ProductServiceErrorCode.INTERNAL_ERROR.getCode());
        assertEquals(Integer.MAX_VALUE, skuMapper.selectById(sku.getId()).getStock());
    }

    /**
     * PRD §6.2 (7) 防超卖场景。10 个线程同时对同一个仅剩 1 件库存的可售 SKU 各扣 1 件。
     * 预期恰好 1 个请求成功、9 个请求返回库存不足（业务码 4202），无其他异常，数据库库存最终为 0。
     */
    @Test
    void concurrentDeductOnLastStockAllowsExactlyOneSuccessAndLeavesZeroStock() throws Exception {
        // Arrange
        // 用有效卖家身份创建类目和库存为 1 的 SKU，再上架商品，使 SKU 满足扣减条件。
        String token = issueToken(VALID_SELLER_ACCOUNT_ID, "SELLER", "valid-seller");
        long categoryId = createCategory(token, 0L, "限量款", 1);
        JsonNode created = expectSuccess(performJson(HttpMethod.POST, ProductApiConstants.PRODUCTS, token, Map.of(
                "name", "限量联名 T 恤",
                "categoryId", categoryId,
                "skus", List.of(Map.of("spec", "限量白色 M", "price", 9900L, "stock", 1)))));
        long productId = created.path("id").asLong();
        long skuId = created.path("skus").get(0).path("id").asLong();
        expectSuccess(performJson(HttpMethod.PUT, "/api/products/" + productId + "/on", token, null));

        // 固定线程池提供 10 个工作线程，让所有任务都能先到达等待起跑的位置。
        int threadCount = 10;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);

        // ready 从 10 开始，每就绪一个线程就减 1，主线程用它确认所有线程都已到位。
        CountDownLatch ready = new CountDownLatch(threadCount);

        // start 从 1 开始，归零时一次性放行所有等待中的工作线程。
        CountDownLatch start = new CountDownLatch(1);

        // done 从 10 开始，每结束一次扣减尝试就减 1，主线程用它等待所有请求处理完毕。
        CountDownLatch done = new CountDownLatch(threadCount);

        // 每个 Future 保存一个工作线程的结果，供主线程统一汇总和断言。
        List<Future<DeductOutcome>> futures = new ArrayList<>();

        try {
            for (int i = 0; i < threadCount; i++) {
                futures.add(executor.submit(() -> {
                    // 先报告就绪，再等待主线程发出起跑信号。
                    ready.countDown();
                    start.await(10, TimeUnit.SECONDS);
                    try {
                        // 所有线程都请求同一个 SKU 的扣减接口，每次扣 1 件，模拟争抢最后一件库存。
                        MvcResult result = performJson(HttpMethod.POST,
                                "/internal/skus/" + skuId + "/deduct", token, Map.of("quantity", 1));

                        // 记录 HTTP 状态码、业务码和响应 data，供主线程区分成功和库存不足。
                        int httpStatus = result.getResponse().getStatus();
                        JsonNode body = json.readTree(result.getResponse().getContentAsString(StandardCharsets.UTF_8));
                        return new DeductOutcome(httpStatus, body.path("code").asInt(-1),
                                body.path("data").asBoolean(false), null);
                    } catch (Throwable error) {
                        // 保留工作线程抛出的异常，由主线程统一判定为意外结果。
                        return new DeductOutcome(-1, -1, false, error);
                    } finally {
                        // 无论请求正常返回还是处理时抛出异常，都通知主线程这次扣减尝试已结束。
                        done.countDown();
                    }
                }));
            }

            // Act
            // 等齐 10 个线程再放行，使请求集中发出。就绪和完成都设置了等待上限。
            assertTrue(ready.await(10, TimeUnit.SECONDS));
            start.countDown();
            assertTrue(done.await(30, TimeUnit.SECONDS));

            // Assert
            // 成功必须同时满足 HTTP 200、业务成功码和 data=true。
            // 库存不足必须同时满足 HTTP 409 和业务码 4202，其余结果都记录为意外。
            int successCount = 0;
            int stockNotEnoughCount = 0;
            List<DeductOutcome> unexpected = Collections.synchronizedList(new ArrayList<>());
            for (Future<DeductOutcome> future : futures) {
                DeductOutcome outcome = future.get(5, TimeUnit.SECONDS);
                if (outcome.error() != null) {
                    unexpected.add(outcome);
                } else if (outcome.httpStatus() == 200
                        && outcome.code() == ProductServiceErrorCode.SUCCESS.getCode()
                        && outcome.data()) {
                    successCount++;
                } else if (outcome.httpStatus() == 409
                        && outcome.code() == ProductServiceErrorCode.STOCK_NOT_ENOUGH.getCode()) {
                    stockNotEnoughCount++;
                } else {
                    unexpected.add(outcome);
                }
            }

            // 核对 10 个请求的结果，必须恰好 1 次成功、9 次库存不足，且没有其他异常。
            assertTrue(unexpected.isEmpty(), "Unexpected outcomes: " + unexpected);
            assertEquals(1, successCount);
            assertEquals(9, stockNotEnoughCount);

            // 直接查库确认最后一件确实被扣掉，最终库存恰好为 0。
            SkuPO finalSku = skuMapper.selectById(skuId);
            assertNotNull(finalSku);
            assertEquals(0, finalSku.getStock());
        } finally {
            // 即使测试超时或断言失败，也关闭线程池，避免遗留工作线程。
            executor.shutdownNow();
        }
    }

    /** Review P1: 并发互设父类目（A->B 与 B->A）时，基于 FOR UPDATE 锁定与父链重检保证至多一方成功、另一方被拦截且不形成环。 */
    @Test
    void concurrentCrossParentUpdatesPreventCategoryCycle() throws Exception {
        // Arrange
        String token = issueToken(OPERATOR_ACCOUNT_ID, "ADMIN", "operator");
        long categoryA = createCategory(token, 0L, "并发类目A", 1);
        long categoryB = createCategory(token, 0L, "并发类目B", 2);

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(2);
        List<Future<CategoryMoveOutcome>> futures = new ArrayList<>();

        try {
            futures.add(submitCategoryMove(executor, ready, start, done, token, categoryA, categoryB));
            futures.add(submitCategoryMove(executor, ready, start, done, token, categoryB, categoryA));

            // Act
            assertTrue(ready.await(10, TimeUnit.SECONDS));
            start.countDown();
            assertTrue(done.await(30, TimeUnit.SECONDS));

            // Assert
            int successCount = 0;
            int cycleCount = 0;
            int conflictCount = 0;
            List<CategoryMoveOutcome> unexpected = new ArrayList<>();
            for (Future<CategoryMoveOutcome> future : futures) {
                CategoryMoveOutcome outcome = future.get(5, TimeUnit.SECONDS);
                if (outcome.error() != null) {
                    unexpected.add(outcome);
                } else if (outcome.httpStatus() == 200
                        && outcome.code() == ProductServiceErrorCode.SUCCESS.getCode()) {
                    successCount++;
                } else if (outcome.httpStatus() == 400
                        && outcome.code() == ProductServiceErrorCode.CATEGORY_CYCLE.getCode()) {
                    cycleCount++;
                } else if (outcome.httpStatus() == 409
                        && outcome.code() == ProductServiceErrorCode.CONFLICT.getCode()) {
                    conflictCount++;
                } else {
                    unexpected.add(outcome);
                }
            }

            assertTrue(unexpected.isEmpty(), "Unexpected outcomes: " + unexpected);
            assertEquals(1, successCount, "Expected exactly 1 concurrent move to succeed");
            assertEquals(1, cycleCount + conflictCount, "Expected the other move to be rejected as cycle or conflict");

            CategoryPO aAfter = categoryMapper.selectById(categoryA);
            CategoryPO bAfter = categoryMapper.selectById(categoryB);
            assertNotNull(aAfter);
            assertNotNull(bAfter);
            boolean aIsRoot = aAfter.getParentId() == 0L && aAfter.getLevel() == 1
                    && bAfter.getParentId() == categoryA && bAfter.getLevel() == 2;
            boolean bIsRoot = bAfter.getParentId() == 0L && bAfter.getLevel() == 1
                    && aAfter.getParentId() == categoryB && aAfter.getLevel() == 2;
            assertTrue(aIsRoot ^ bIsRoot, "Final categories must form a valid acyclic 2-level tree");

            JsonNode tree = expectSuccess(performJson(HttpMethod.GET, ProductApiConstants.CATEGORY_TREE, token, null));
            assertEquals(1, tree.size());
            assertEquals(1, tree.get(0).path("children").size());
        } finally {
            executor.shutdownNow();
        }
    }

    /** Spec-6: 发布双 SKU 商品时第 2 条 SKU 落库失败（超长 spec 触发 DB 约束）必须回滚 SPU 和第 1 条 SKU，并允许随后重试成功。 */
    @Test
    void secondSkuInsertFailureRollsBackProductAndFirstSku() throws Exception {
        // Arrange
        String token = issueToken(VALID_SELLER_ACCOUNT_ID, "SELLER", "valid-seller");
        long categoryId = createCategory(token, 0L, "回滚测试类目", 1);
        Map<String, Object> failingPayload = Map.of(
                "name", "回滚测试商品",
                "categoryId", categoryId,
                "skus", List.of(
                        Map.of("spec", "正常规格 M", "price", 9900L, "stock", 5),
                        Map.of("spec", "x".repeat(129), "price", 9900L, "stock", 5)
                ));

        // Act
        MvcResult failed = performJson(HttpMethod.POST, ProductApiConstants.PRODUCTS, token, failingPayload);

        // Assert: SPU 与第 1 条 SKU 均已完整回滚
        expectError(failed, 500, ProductServiceErrorCode.INTERNAL_ERROR.getCode());
        assertEquals(0L, productMapper.selectCount(null));
        assertEquals(0L, skuMapper.selectCount(null));

        // Act & Assert: 修正第 2 条 SKU 规格后重试发布成功
        Map<String, Object> validPayload = Map.of(
                "name", "回滚测试商品",
                "categoryId", categoryId,
                "skus", List.of(
                        Map.of("spec", "正常规格 M", "price", 9900L, "stock", 5),
                        Map.of("spec", "正常规格 L", "price", 9900L, "stock", 5)
                ));
        JsonNode retried = expectSuccess(performJson(HttpMethod.POST, ProductApiConstants.PRODUCTS, token, validPayload));
        assertEquals(2, retried.path("skus").size());
        assertEquals(1L, productMapper.selectCount(null));
        assertEquals(2L, skuMapper.selectCount(null));
    }

    private Future<CategoryMoveOutcome> submitCategoryMove(
            ExecutorService executor,
            CountDownLatch ready,
            CountDownLatch start,
            CountDownLatch done,
            String token,
            long targetId,
            long newParentId) {
        return executor.submit(() -> {
            ready.countDown();
            start.await(10, TimeUnit.SECONDS);
            try {
                MvcResult result = performJson(HttpMethod.PUT, "/api/categories/" + targetId, token,
                        Map.of("parentId", newParentId));
                int httpStatus = result.getResponse().getStatus();
                JsonNode body = json.readTree(result.getResponse().getContentAsString(StandardCharsets.UTF_8));
                return new CategoryMoveOutcome(httpStatus, body.path("code").asInt(-1), null);
            } catch (Throwable error) {
                return new CategoryMoveOutcome(-1, -1, error);
            } finally {
                done.countDown();
            }
        });
    }

    private static void registerSellerRoute(long accountId, String payload) {
        userServiceMockServer.createContext("/api/sellers/account/" + accountId, exchange -> {
            byte[] bytes = payload.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
            exchange.sendResponseHeaders(200, bytes.length);
            try (var body = exchange.getResponseBody()) {
                body.write(bytes);
            }
        });
    }

    private long createCategory(String token, long parentId, String name, int sort) throws Exception {
        JsonNode created = expectSuccess(performJson(HttpMethod.POST, ProductApiConstants.CATEGORIES, token,
                Map.of("parentId", parentId, "name", name, "sort", sort, "status", 1)));
        return created.path("id").asLong();
    }

    private ProductPO insertProduct(long categoryId, ProductStatusEnum status) {
        long now = System.currentTimeMillis();
        ProductPO po = new ProductPO();
        po.setName("测试商品-" + now);
        po.setCategoryId(categoryId);
        po.setStatus(status.name());
        po.setAttributes("{}");
        po.setCreatedAt(now);
        po.setUpdatedAt(now);
        po.setVersion(0);
        productMapper.insert(po);
        return po;
    }

    private SkuPO insertSku(long productId, String spec, long price, int stock, int status) {
        long now = System.currentTimeMillis();
        SkuPO po = new SkuPO();
        po.setProductId(productId);
        po.setSpec(spec);
        po.setPrice(price);
        po.setStock(stock);
        po.setStatus(status);
        po.setCreatedAt(now);
        po.setUpdatedAt(now);
        po.setVersion(0);
        skuMapper.insert(po);
        return po;
    }

    private String issueToken(long accountId, String role, String name) {
        return tokenAbilityProvider.getDefault().issue(new UserContext(accountId, accountId, role, name));
    }

    private String issueExpiredToken(long accountId, String role, String name) {
        long now = System.currentTimeMillis();
        SecretKey key = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
        return Jwts.builder()
                .subject(String.valueOf(accountId))
                .claim(AuthConstants.CLAIM_USER_ID, accountId)
                .claim(AuthConstants.CLAIM_ROLE, role)
                .claim(AuthConstants.CLAIM_NAME, name)
                .issuedAt(new Date(now - 120_000L))
                .expiration(new Date(now - 60_000L))
                .signWith(key)
                .compact();
    }

    private MvcResult performJson(HttpMethod method, String path, String token, Object body) throws Exception {
        String raw = body == null ? null : json.writeValueAsString(body);
        return performRawJson(method, path, token, raw);
    }

    private MvcResult performRawJson(HttpMethod method, String path, String token, String rawBody) throws Exception {
        MockHttpServletRequestBuilder builder = request(method, path);
        if (token != null) {
            builder.header(AuthConstants.TOKEN_HEADER, AuthConstants.BEARER_PREFIX + token);
        }
        if (rawBody != null) {
            builder.contentType(MediaType.APPLICATION_JSON).content(rawBody);
        }
        return mockMvc.perform(builder).andReturn();
    }

    private JsonNode expectSuccess(MvcResult result) throws Exception {
        String content = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertEquals(200, result.getResponse().getStatus(), content);
        JsonNode root = json.readTree(content);
        assertEquals(ProductServiceErrorCode.SUCCESS.getCode(), root.path("code").asInt(-1), content);
        return root.path("data");
    }

    private void expectError(MvcResult result, int expectedHttpStatus, int expectedCode) throws Exception {
        String content = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertEquals(expectedHttpStatus, result.getResponse().getStatus(), content);
        JsonNode root = json.readTree(content);
        assertEquals(expectedCode, root.path("code").asInt(-1), content);
    }

    private record DeductOutcome(int httpStatus, int code, boolean data, Throwable error) {
    }

    private record CategoryMoveOutcome(int httpStatus, int code, Throwable error) {
    }
}
