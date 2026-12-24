package com.xingyun.training.product.application.security;

import com.xingyun.training.product.common.model.LoginUser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 单元测试：InternalRoleInterceptor（/internal/** 仅允许 BUYER 或 SELLER）。
 */
class InternalRoleInterceptorTest {

    private final InternalRoleInterceptor interceptor = new InternalRoleInterceptor();

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    private MockHttpServletRequest request(String method) {
        return new MockHttpServletRequest(method, "/internal/skus/1/deduct");
    }

    @Test
    void preHandleShouldPassForBuyer() throws Exception {
        UserContext.set(new LoginUser(1L, 200L, "BUYER", "买家"));

        assertTrue(interceptor.preHandle(request("POST"), new MockHttpServletResponse(), new Object()));
    }

    @Test
    void preHandleShouldPassForSeller() throws Exception {
        UserContext.set(new LoginUser(1L, 100L, "SELLER", "卖家"));

        assertTrue(interceptor.preHandle(request("POST"), new MockHttpServletResponse(), new Object()));
    }

    @Test
    void preHandleShouldReturnForbiddenForOtherRole() throws Exception {
        UserContext.set(new LoginUser(1L, 300L, "ADMIN", "管理员"));
        MockHttpServletResponse response = new MockHttpServletResponse();

        boolean passed = interceptor.preHandle(request("POST"), response, new Object());

        assertFalse(passed);
        assertEquals(403, response.getStatus());
        assertTrue(response.getContentAsString().contains("\"code\":403"));
    }

    @Test
    void preHandleShouldReturnForbiddenWhenContextMissing() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();

        boolean passed = interceptor.preHandle(request("POST"), response, new Object());

        assertFalse(passed);
        assertEquals(403, response.getStatus());
    }

    @Test
    void preHandleShouldPassOptions() throws Exception {
        assertTrue(interceptor.preHandle(request("OPTIONS"), new MockHttpServletResponse(), new Object()));
    }
}
