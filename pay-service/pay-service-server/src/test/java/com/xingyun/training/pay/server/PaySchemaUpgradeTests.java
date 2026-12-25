package com.xingyun.training.pay.server;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ScriptUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 在独立内存库执行真实增量脚本，验证已有明细数据保留且未知编号保持为空。
 *
 * @author 郭子杰
 * @date 2026-12-25
 */
class PaySchemaUpgradeTests {

    @Test
    void addsNullableDeductionIdWithoutRecreatingHistoricalItem() throws Exception {
        // Arrange：同一连接持有专用内存库，关闭后释放，不访问开发数据库。
        try (Connection connection = DriverManager.getConnection(
                "jdbc:h2:mem:pay_step5_upgrade;MODE=MySQL", "sa", "");
             Statement statement = connection.createStatement()) {
            statement.execute("""
                    CREATE TABLE order_item (
                        id BIGINT AUTO_INCREMENT PRIMARY KEY,
                        order_no VARCHAR(64) NOT NULL,
                        sku_id BIGINT NOT NULL,
                        product_name VARCHAR(128),
                        price BIGINT NOT NULL,
                        quantity INT NOT NULL,
                        amount BIGINT NOT NULL,
                        created_at BIGINT,
                        updated_at BIGINT,
                        version INT DEFAULT 0
                    )
                    """);
            statement.executeUpdate("""
                    INSERT INTO order_item (order_no, sku_id, product_name, price, quantity, amount)
                    VALUES ('LEGACY-ORDER', 101, '旧订单快照', 1000, 2, 2000)
                    """);

            // Act：直接读取交付给用户的脚本，而不是在测试里复制 ALTER 语句。
            ScriptUtils.executeSqlScript(connection, new ClassPathResource(
                    "db/upgrade/V20261225_01__add_order_item_deduct_request_id.sql"));

            // Assert：原主键、快照、金额都保留；不能为历史未知扣减伪造新编号。
            try (ResultSet row = statement.executeQuery("SELECT * FROM order_item")) {
                assertTrue(row.next());
                assertEquals(1L, row.getLong("id"));
                assertEquals("LEGACY-ORDER", row.getString("order_no"));
                assertEquals("旧订单快照", row.getString("product_name"));
                assertEquals(1000L, row.getLong("price"));
                assertEquals(2, row.getInt("quantity"));
                assertEquals(2000L, row.getLong("amount"));
                assertNull(row.getString("deduct_request_id"));
            }
            assertEquals(1, statement.executeUpdate("""
                    INSERT INTO order_item
                        (order_no, sku_id, price, quantity, amount, deduct_request_id)
                    VALUES ('NEW-ORDER', 102, 2500, 1, 2500, 'NEW-ORDER-SKU102')
                    """));
            try (ResultSet row = statement.executeQuery(
                    "SELECT deduct_request_id FROM order_item WHERE order_no = 'NEW-ORDER'")) {
                assertTrue(row.next());
                assertEquals("NEW-ORDER-SKU102", row.getString("deduct_request_id"));
            }
        }
    }
}
