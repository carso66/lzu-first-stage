package com.xingyun.training.pay.server;

import com.xingyun.training.pay.common.domain.response.ApiResponse;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * <p> @description 支付服务 H2 初始化与现有 HTTP 鉴权链路回归测试。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class PayServiceApplicationTests {

    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void shouldInitializeTradeTables() {
        // Arrange
        List<String> expected = List.of("orders", "order_item", "payment");

        // Act
        List<String> actual = jdbcTemplate.queryForList(
                "SELECT TABLE_NAME FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_SCHEMA = 'public'",
                String.class);

        // Assert
        assertTrue(actual.containsAll(expected));
    }

    @Test
    void shouldRejectOrderQueryWithoutLogin() {
        // Arrange
        String url = "/api/orders/unknown";

        // Act
        ResponseEntity<ApiResponse> response = restTemplate.getForEntity(url, ApiResponse.class);

        // Assert
        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(PayServiceErrorCode.UNAUTHORIZED.getCode(), response.getBody().getCode());
        assertEquals("缺少 token", response.getBody().getMessage());
    }
}
