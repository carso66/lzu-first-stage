package com.xingyun.training.pay.server;

import com.xingyun.training.pay.common.model.LoginUser;
import com.xingyun.training.pay.domain.service.TokenService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * <p> @description Spring 上下文测试：PayServiceApplicationTests。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@SpringBootTest
@AutoConfigureMockMvc
class PayServiceApplicationTests {

    @Autowired
    private MockMvc mvc;

    @MockBean
    private TokenService tokenService;

    @BeforeEach
    void buyerIdentity() {
        when(tokenService.parse("contract-test"))
                .thenReturn(new LoginUser(10L, 20L, "BUYER", "测试买家"));
    }

    @Test
    void contextLoads() {
    }

    @Test
    void rejectsInvalidNestedQuantityBeforeTodoFacade() throws Exception {
        mvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer contract-test")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"skuId\":101,\"quantity\":0}]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    void rejectsFractionalQuantityInsteadOfSilentlyTruncating() throws Exception {
        mvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer contract-test")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"skuId\":101,\"quantity\":1.5}]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    void rejectsUnsupportedPaymentChannelBeforeTodoFacade() throws Exception {
        mvc.perform(post("/api/payments")
                        .header("Authorization", "Bearer contract-test")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderNo\":\"ORDER001\",\"channel\":\"WECHAT\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    void stillRequiresLoginBeforeRequestValidation() throws Exception {
        mvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[]}"))
                .andExpect(status().isUnauthorized());
    }
}
