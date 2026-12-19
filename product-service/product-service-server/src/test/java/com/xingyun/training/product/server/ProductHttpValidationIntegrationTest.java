package com.xingyun.training.product.server;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xingyun.training.product.common.model.LoginUser;
import com.xingyun.training.product.domain.service.TokenService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * <p> @description HTTP 校验与鉴权集成测试：Token、VO 分层、小数拒绝与无写入。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@SpringBootTest
@AutoConfigureMockMvc
class ProductHttpValidationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void cleanTables() {
        jdbcTemplate.update("DELETE FROM sku");
        jdbcTemplate.update("DELETE FROM product");
        jdbcTemplate.update("DELETE FROM attribute_template");
        jdbcTemplate.update("DELETE FROM category");
    }

    @Test
    void missingTokenIsRejectedForApiAndInternalPaths() throws Exception {
        mockMvc.perform(get("/api/categories/tree"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));
        mockMvc.perform(get("/internal/skus/1"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    void rejectsMalformedAndInvalidPayloadsWithoutDatabaseWrites() throws Exception {
        String token = "Bearer " + tokenService.issue(new LoginUser(42L, 1L, "SELLER", "tester"));
        String sku = "{\"spec\":\"M\",\"price\":9900,\"stock\":1,\"status\":1}";

        mockMvc.perform(post("/api/products")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"T恤\",\"categoryId\":1,\"skus\":[{\"spec\":\"M\",\"price\":9900.9,\"stock\":1,\"status\":1}]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));

        mockMvc.perform(post("/api/products")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"T恤\",\"categoryId\":1,\"skus\":[null]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));

        mockMvc.perform(post("/api/products")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"   \",\"categoryId\":1,\"skus\":[" + sku + "]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));

        mockMvc.perform(post("/api/products")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"T恤\",\"categoryId\":1,\"skus\":[{\"spec\":\"M\",\"price\":0,\"stock\":1,\"status\":1}]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));

        mockMvc.perform(post("/api/products")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"T恤\",\"categoryId\":1,\"skus\":[{\"spec\":\"M\",\"price\":9900,\"stock\":1,\"status\":2}]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));

        Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM product", Integer.class);
        org.junit.jupiter.api.Assertions.assertEquals(0, count);
    }

    @Test
    void rejectsInvalidQueryParamsAndPathVariables() throws Exception {
        String token = "Bearer " + tokenService.issue(new LoginUser(42L, 1L, "SELLER", "tester"));

        mockMvc.perform(get("/api/products/page").param("status", "UNKNOWN")
                        .header("Authorization", token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
        mockMvc.perform(get("/api/products/page").param("size", "101")
                        .header("Authorization", token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
        mockMvc.perform(get("/api/products/not-a-number")
                        .header("Authorization", token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));

        mockMvc.perform(post("/internal/skus/1/deduct")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":1.9}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    void mvcObjectMapperDisablesFloatToIntCoercion() {
        assertThrows(Exception.class, () -> objectMapper.readValue("9900.9", Long.class));
        assertThrows(Exception.class, () -> objectMapper.readValue("1.9", Integer.class));
    }
}
