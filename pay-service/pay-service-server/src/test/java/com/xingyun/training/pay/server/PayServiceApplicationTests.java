package com.xingyun.training.pay.server;

import com.xingyun.training.pay.common.domain.dto.account.LoginUser;
import com.xingyun.training.pay.common.domain.response.ApiResponse;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.domain.service.TokenService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * <p> @description 支付服务 H2 初始化、HTTP 鉴权与请求契约回归测试。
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

    @Autowired
    private TokenService tokenService;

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

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            /api/orders   | {}                                       | items
            /api/orders   | {"items":[]}                             | items
            /api/orders   | {"items":[null]}                         | items[0]
            /api/orders   | {"items":[{"quantity":1}]}              | items[0].skuId
            /api/orders   | {"items":[{"skuId":101,"quantity":0}]}   | items[0].quantity
            /api/payments | {"orderNo":"ORD101"}                     | channel
            /api/payments | {"orderNo":"ORD101","channel":"OTHER"}   | channel
            /api/payments | {"channel":"MOCK"}                       | orderNo
            """)
    void shouldRejectInvalidCreateRequests(String url, String json, String field) {
        // Arrange
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(tokenService.issue(new LoginUser(101L, 23L, "BUYER", "契约测试")));
        HttpEntity<String> request = new HttpEntity<>(json, headers);

        // Act
        ResponseEntity<ApiResponse> response = restTemplate.postForEntity(url, request, ApiResponse.class);

        // Assert
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(PayServiceErrorCode.PARAM_ERROR.getCode(), response.getBody().getCode());
        assertTrue(response.getBody().getMessage().startsWith(field + " "), response.getBody().getMessage());
    }
}
