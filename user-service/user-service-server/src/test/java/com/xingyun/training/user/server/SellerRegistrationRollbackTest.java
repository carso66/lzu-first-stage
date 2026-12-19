package com.xingyun.training.user.server;

import com.fasterxml.jackson.databind.JsonNode;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

/** 用独立 H2 库制造卖家表插入失败，确认之前插入的账号也回滚。 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.datasource.url=jdbc:h2:mem:week1_rollback;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE")
class SellerRegistrationRollbackTest {
    @LocalServerPort private int port;
    @Autowired private TestRestTemplate http;
    @Autowired private JdbcTemplate jdbc;

    @Test
    void sellerInsertFailureRollsBackAccountAndAllowsRetry() {
        // Arrange：只有这个测试库增加临时约束，不修改正式 schema。
        long number = Math.abs(System.nanoTime());
        String account = "rollback" + number;
        Map<String, Object> request = Map.of(
                "account", account, "password", "123456", "name", "回滚测试",
                "phone", "137" + String.format("%08d", number % 100_000_000),
                "shopName", "ROLLBACK_TEST_SHOP");
        int accountsBefore = count("account");
        int sellersBefore = count("seller");
        jdbc.execute("alter table seller add constraint reject_rollback_shop check (shop_name <> 'ROLLBACK_TEST_SHOP')");
        try {
            // Act：账号插入成功后，卖家插入会被测试约束拒绝。
            ResponseEntity<JsonNode> response = register(request);
            // Assert：异常不能被吞掉，两张表均无本次新增记录。
            assertEquals(500, response.getStatusCode().value());
            assertNotNull(response.getBody());
            assertEquals(UserServiceErrorCode.INTERNAL_ERROR.getCode(), response.getBody().path("code").asInt(-1));
            assertEquals(accountsBefore, count("account"));
            assertEquals(sellersBefore, count("seller"));
            assertEquals(0, jdbc.queryForObject("select count(*) from account where account = ?", Integer.class, account));
        } finally {
            jdbc.execute("alter table seller drop constraint reject_rollback_shop");
        }
        // 移除故障后，同一账号可重新注册，证明没有留下半条注册数据。
        ResponseEntity<JsonNode> retry = register(request);
        assertEquals(200, retry.getStatusCode().value());
        assertNotNull(retry.getBody());
        assertEquals(0, retry.getBody().path("code").asInt(-1));
        assertEquals(accountsBefore + 1, count("account"));
        assertEquals(sellersBefore + 1, count("seller"));
    }

    private int count(String table) {
        // table 只来自本类中的固定表名。
        return jdbc.queryForObject("select count(*) from " + table, Integer.class);
    }

    private ResponseEntity<JsonNode> register(Map<String, Object> request) {
        return http.postForEntity("http://localhost:" + port + "/api/sellers/register", request, JsonNode.class);
    }
}
