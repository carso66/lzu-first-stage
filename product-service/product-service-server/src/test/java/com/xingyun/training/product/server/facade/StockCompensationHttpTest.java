package com.xingyun.training.product.server.facade;

import com.fasterxml.jackson.databind.JsonNode;
import com.xingyun.training.product.common.model.LoginUser;
import com.xingyun.training.product.domain.service.TokenService;
import com.xingyun.training.product.infrastructure.db.repository.StockDeductionRepositoryImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;

/** 真实 HTTP 和独立 H2 验证幂等、身份、回补事务及并发。 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.cloud.nacos.discovery.enabled=false",
        "server.address=127.0.0.1",
        "spring.datasource.url=jdbc:h2:mem:stock_restore_http;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE"
})
class StockCompensationHttpTest {
    @Autowired private TestRestTemplate http;
    @Autowired private TokenService tokens;
    @Autowired private JdbcTemplate jdbc;
    @SpyBean private StockDeductionRepositoryImpl records;

    private String buyer;

    @BeforeEach
    void prepare() {
        for (String table : List.of("stock_deduction", "sku", "product", "attribute_template", "category")) {
            jdbc.update("DELETE FROM " + table);
        }
        jdbc.update("INSERT INTO category(id,parent_id,name,level,sort,status) VALUES(801,0,'测试',1,1,1)");
        jdbc.update("INSERT INTO product(id,name,seller_id,category_id,status,attributes) VALUES(801,'测试商品',3,801,'ON','{}')");
        jdbc.update("INSERT INTO sku(id,product_id,spec,price,stock,status) VALUES(801,801,'红色-M',9900,10,1)");
        jdbc.update("INSERT INTO sku(id,product_id,spec,price,stock,status) VALUES(802,801,'蓝色-L',9900,10,1)");
        http.getRestTemplate().setRequestFactory(new JdkClientHttpRequestFactory());
        buyer = tokens.issue(new LoginUser(20L, 7L, "BUYER", "买家"));
    }

    private JsonNode send(String action, long skuId, Object body, String token, int status, int code) {
        HttpHeaders headers = new HttpHeaders();
        if (token != null) {
            headers.setBearerAuth(token);
        }
        var response = http.exchange("/internal/skus/" + skuId + "/" + action,
                HttpMethod.POST, new HttpEntity<>(body, headers), JsonNode.class);
        JsonNode json = response.getBody();
        assertNotNull(json);
        assertEquals(status, response.getStatusCode().value(), json::toString);
        assertEquals(code, json.required("code").asInt(), json::toString);
        if (status == 200) {
            assertTrue(json.required("data").isBoolean() && json.required("data").booleanValue());
        }
        return json;
    }

    private Map<String, Object> request(String id, int quantity) {
        return Map.of("deductRequestId", id, "quantity", quantity);
    }

    private void deduct(String id, int quantity) {
        send("deduct", 801, request(id, quantity), buyer, 200, 0);
    }

    private void restore(String id, int quantity) {
        send("restore", 801, request(id, quantity), buyer, 200, 0);
    }

    private int stock(long id) {
        return jdbc.queryForObject("SELECT stock FROM sku WHERE id=?", Integer.class, id);
    }

    private int recordCount() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM stock_deduction", Integer.class);
    }

    @Test
    void shouldReplayDeductionAndRestoreEvenAfterTakingProductOff() {
        // Arrange
        deduct("ORDER1-SKU801", 2);
        jdbc.update("UPDATE product SET status='OFF' WHERE id=801");
        jdbc.update("UPDATE sku SET status=0 WHERE id=801");
        // Act
        deduct("ORDER1-SKU801", 2);
        assertEquals(8, stock(801));
        restore("ORDER1-SKU801", 2);
        restore("ORDER1-SKU801", 2);
        send("deduct", 801, request("ORDER1-SKU801", 2), buyer, 409, 4204);
        // Assert
        assertEquals(10, stock(801));
        assertEquals(1, recordCount());
        assertEquals("RESTORED", jdbc.queryForObject(
                "SELECT status FROM stock_deduction WHERE deduct_request_id='ORDER1-SKU801'", String.class));
        assertEquals("OFF", jdbc.queryForObject("SELECT status FROM product WHERE id=801", String.class));
        assertEquals(0, jdbc.queryForObject("SELECT status FROM sku WHERE id=801", Integer.class));
    }

    @Test
    void shouldRejectMismatchedContentsAndAnotherBuyerWithoutChangingStock() {
        // Arrange
        deduct("ORDER2-SKU801", 2);
        String other = tokens.issue(new LoginUser(21L, 8L, "BUYER", "另一买家"));
        // Act
        for (String action : List.of("deduct", "restore")) {
            send(action, 801, request("ORDER2-SKU801", 1), buyer, 409, 4204);
            send(action, 802, request("ORDER2-SKU801", 2), buyer, 409, 4204);
            send(action, 801, request("ORDER2-SKU801", 2), other, 403, 403);
        }
        send("restore", 801, request("MISSING", 2), buyer, 404, 4203);
        send("restore", 999999, request("ORDER2-SKU801", 2), buyer, 404, 4201);
        // Assert
        assertEquals(8, stock(801));
        assertEquals(10, stock(802));
        assertEquals(1, recordCount());
    }

    @Test
    void shouldValidateInputAndBuyerBeforeAnyInventoryChange() {
        // Arrange
        String seller = tokens.issue(new LoginUser(10L, 3L, "SELLER", "卖家"));
        String noProfile = tokens.issue(new LoginUser(20L, null, "BUYER", "仅账号"));
        // Act
        for (String action : List.of("deduct", "restore")) {
            send(action, 801, request("AUTH", 1), null, 401, 401);
            send(action, 801, request("AUTH", 1), seller, 403, 403);
            send(action, 801, request("AUTH", 1), noProfile, 403, 403);
            for (String bad : List.of("", " ", "中文", "x".repeat(129), "bad.id")) {
                send(action, 801, request(bad, 1), buyer, 400, 400);
            }
            send(action, 801, request("BAD-QTY", 0), buyer, 400, 400);
            send(action, 801, request("BAD-QTY", -1), buyer, 400, 400);
            send(action, 801, Map.of("quantity", 1.5, "deductRequestId", "BAD-QTY"), buyer, 400, 400);
        }
        send("restore", 801, Map.of("quantity", 1), buyer, 400, 400);
        send("restore", 801, Map.of("deductRequestId", "MISSING-QTY"), buyer, 400, 400);
        // Assert
        assertEquals(10, stock(801));
        assertEquals(0, recordCount());
    }

    @Test
    void shouldKeepLegacyDeductionButNotInventItsRestoreRecord() {
        // Arrange / Act
        send("deduct", 801, Map.of("quantity", 2), buyer, 200, 0);
        send("deduct", 801, Map.of("quantity", 2), buyer, 200, 0);
        send("restore", 801, request("LEGACY", 4), buyer, 404, 4203);
        // Assert
        assertEquals(6, stock(801));
        assertEquals(0, recordCount());
    }

    @Test
    void shouldNotCreateRecordsWhenProductOrStockRejectsDeduction() {
        // Arrange / Act
        send("deduct", 801, request("INSUFFICIENT", 11), buyer, 409, 4202);
        jdbc.update("UPDATE sku SET status=0 WHERE id=801");
        send("deduct", 801, request("DISABLED", 1), buyer, 409, 4202);
        jdbc.update("UPDATE sku SET status=1 WHERE id=801");
        for (String state : List.of("DRAFT", "OFF")) {
            jdbc.update("UPDATE product SET status=? WHERE id=801", state);
            send("deduct", 801, request(state, 1), buyer, 409, 4202);
        }
        // Assert
        assertEquals(10, stock(801));
        assertEquals(0, recordCount());
    }

    @Test
    void shouldRollBackStockIfSavingDeductionRecordFails() {
        // Arrange
        doThrow(new IllegalStateException("模拟记录保存失败")).when(records).save(any());
        // Act
        send("deduct", 801, request("WRITE-FAIL", 2), buyer, 500, 500);
        // Assert
        assertEquals(10, stock(801));
        assertEquals(0, recordCount());
    }

    @Test
    void shouldRollBackRestoreStatusWhenStockWouldOverflow() {
        // Arrange
        deduct("OVERFLOW", 2);
        jdbc.update("UPDATE sku SET stock=? WHERE id=801", Integer.MAX_VALUE);
        // Act
        send("restore", 801, request("OVERFLOW", 2), buyer, 409, 4205);
        // Assert
        assertEquals(Integer.MAX_VALUE, stock(801));
        assertEquals("DEDUCTED", jdbc.queryForObject(
                "SELECT status FROM stock_deduction WHERE deduct_request_id='OVERFLOW'", String.class));
        jdbc.update("UPDATE sku SET stock=8 WHERE id=801");
        restore("OVERFLOW", 2);
        assertEquals(10, stock(801));
    }

    private void concurrently(Callable<Void> action) throws Exception {
        CountDownLatch ready = new CountDownLatch(10);
        CountDownLatch start = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(10)) {
            var futures = new ArrayList<Future<Void>>();
            for (int n = 0; n < 10; n++) {
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    if (!start.await(10, TimeUnit.SECONDS)) {
                        throw new IllegalStateException("等待并发开始超时");
                    }
                    return action.call();
                }));
            }
            assertTrue(ready.await(10, TimeUnit.SECONDS));
            start.countDown();
            for (var future : futures) {
                future.get(25, TimeUnit.SECONDS);
            }
        }
    }

    @Test
    void shouldDeductAndRestoreOnlyOnceUnderTenConcurrentDuplicates() throws Exception {
        // Arrange / Act
        concurrently(() -> { deduct("CONCURRENT", 2); return null; });
        // Assert
        assertEquals(8, stock(801));
        assertEquals(1, recordCount());
        // Act
        concurrently(() -> { restore("CONCURRENT", 2); return null; });
        // Assert
        assertEquals(10, stock(801));
        assertEquals(1, recordCount());
    }

    @Test
    void shouldRollBackTheLosingProductWhenTwoProductsClaimOneRequestId() throws Exception {
        // Arrange
        jdbc.update("INSERT INTO product(id,name,seller_id,category_id,status,attributes) VALUES(802,'另一商品',3,801,'ON','{}')");
        jdbc.update("INSERT INTO sku(id,product_id,spec,price,stock,status) VALUES(803,802,'绿色-M',9900,10,1)");
        AtomicInteger sequence = new AtomicInteger();
        AtomicInteger successful = new AtomicInteger();
        AtomicInteger conflicted = new AtomicInteger();
        // Act
        concurrently(() -> {
            long skuId = sequence.getAndIncrement() % 2 == 0 ? 801 : 803;
            HttpHeaders headers = new HttpHeaders();
            headers.setBearerAuth(buyer);
            var response = http.exchange("/internal/skus/" + skuId + "/deduct", HttpMethod.POST,
                    new HttpEntity<>(request("CROSS-PRODUCT", 2), headers), JsonNode.class);
            JsonNode json = response.getBody();
            assertNotNull(json);
            if (response.getStatusCode().value() == 200) {
                assertTrue(json.required("data").booleanValue());
                successful.incrementAndGet();
            } else {
                assertEquals(409, response.getStatusCode().value(), json::toString);
                assertEquals(4204, json.required("code").asInt(), json::toString);
                conflicted.incrementAndGet();
            }
            return null;
        });
        // Assert
        assertEquals(5, successful.get());
        assertEquals(5, conflicted.get());
        assertEquals(18, stock(801) + stock(803));
        assertTrue(stock(801) == 10 || stock(803) == 10);
        assertEquals(1, recordCount());
    }
}
