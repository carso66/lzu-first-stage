package com.xingyun.training.pay.application.config;

import com.xingyun.training.pay.application.ability.TokenAbilityProvider;
import com.xingyun.training.pay.application.facade.PaymentFacadeImpl;
import com.xingyun.training.pay.client.domain.response.payment.PaymentResponse;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.common.util.ResponseUtil;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * <p> @description 验证显式开启模拟回调后的路由与鉴权行为。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
@WebMvcTest(controllers = PaymentFacadeImpl.class, properties = "app.payment.mock-callback-enabled=true")
@ContextConfiguration(classes = {PaymentFacadeImpl.class, WebMvcConfig.class, TokenInterceptor.class,
        GlobalExceptionHandler.class})
class MockPaymentCallbackMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private TokenAbilityProvider tokenAbilityProvider;

    @SpyBean
    private PaymentFacadeImpl paymentFacade;

    @Test
    void shouldReachEnabledMockCallbackWithoutToken() throws Exception {
        // Arrange
        String paymentNo = "PAY101";
        PaymentResponse payment = new PaymentResponse();
        payment.setPaymentNo(paymentNo);
        doReturn(ResponseUtil.success(payment)).when(paymentFacade).mockSuccess(paymentNo);

        // Act
        ResultActions result = mockMvc.perform(post("/api/payments/{paymentNo}/mock-success", paymentNo));

        // Assert
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.data.paymentNo").value(paymentNo));
        verifyNoInteractions(tokenAbilityProvider);
    }

    @Test
    void shouldStillRequireTokenForPaymentDetail() throws Exception {
        // Arrange
        String url = "/api/payments/PAY101";

        // Act
        ResultActions result = mockMvc.perform(get(url));

        // Assert
        result.andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(PayServiceErrorCode.UNAUTHORIZED.getCode()));
    }
}
