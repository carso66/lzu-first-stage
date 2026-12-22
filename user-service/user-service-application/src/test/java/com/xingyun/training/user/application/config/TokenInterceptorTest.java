package com.xingyun.training.user.application.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xingyun.training.user.application.ability.TokenAbilityProvider;
import com.xingyun.training.user.common.domain.constants.AuthConstants;
import com.xingyun.training.user.common.exception.UserServiceErrorCode;
import com.xingyun.training.user.domain.ability.token.TokenAbility;
import com.xingyun.training.user.domain.aggregate.account.valueobject.UserContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * <p> @description 单元测试：TokenInterceptorTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-12-22
 **/
class TokenInterceptorTest {

    private final TokenAbilityProvider tokenAbilityProvider = mock(TokenAbilityProvider.class);
    private final TokenAbility tokenAbility = mock(TokenAbility.class);
    private final TokenInterceptor interceptor = new TokenInterceptor(tokenAbilityProvider, new ObjectMapper());

    @AfterEach
    void clearUserContext() {
        UserContextHolder.clear();
    }

    @Test
    void shouldRejectRequestWithoutAuthorizationHeader() throws Exception {
        // Arrange
        MockHttpServletRequest request = request("GET");
        MockHttpServletResponse response = new MockHttpServletResponse();

        // Act
        boolean allowed = interceptor.preHandle(request, response, new Object());

        // Assert
        assertFalse(allowed);
        assertEquals(401, response.getStatus());
        JsonNode body = new ObjectMapper().readTree(response.getContentAsString());
        assertEquals(UserServiceErrorCode.UNAUTHORIZED.getCode(), body.path("code").asInt());
        verifyNoInteractions(tokenAbilityProvider);
    }

    @Test
    void shouldRejectRequestWithNonBearerAuthorization() throws Exception {
        // Arrange
        MockHttpServletRequest request = request("GET");
        request.addHeader(AuthConstants.TOKEN_HEADER, "Basic abc");
        MockHttpServletResponse response = new MockHttpServletResponse();

        // Act
        boolean allowed = interceptor.preHandle(request, response, new Object());

        // Assert
        assertFalse(allowed);
        assertEquals(401, response.getStatus());
        JsonNode body = new ObjectMapper().readTree(response.getContentAsString());
        assertEquals(UserServiceErrorCode.UNAUTHORIZED.getCode(), body.path("code").asInt());
        verifyNoInteractions(tokenAbilityProvider);
    }

    @Test
    void shouldPassThroughOptionsRequest() throws Exception {
        // Arrange
        MockHttpServletRequest request = request("OPTIONS");
        MockHttpServletResponse response = new MockHttpServletResponse();

        // Act
        boolean allowed = interceptor.preHandle(request, response, new Object());

        // Assert
        assertTrue(allowed);
        assertEquals(200, response.getStatus());
        verifyNoInteractions(tokenAbilityProvider);
    }

    @Test
    void shouldParseTokenAndPutUserContext() throws Exception {
        // Arrange
        MockHttpServletRequest request = request("GET");
        request.addHeader(AuthConstants.TOKEN_HEADER, "Bearer valid-token");
        MockHttpServletResponse response = new MockHttpServletResponse();
        UserContext userContext = new UserContext(1L, 1L, "BUYER", "张三");
        when(tokenAbilityProvider.getDefault()).thenReturn(tokenAbility);
        when(tokenAbility.parse("valid-token")).thenReturn(userContext);

        // Act
        boolean allowed = interceptor.preHandle(request, response, new Object());

        // Assert
        assertTrue(allowed);
        assertSame(userContext, UserContextHolder.get());
        verify(tokenAbility).parse("valid-token");
    }

    @Test
    void shouldRejectRequestWhenTokenParseFails() throws Exception {
        // Arrange
        MockHttpServletRequest request = request("GET");
        request.addHeader(AuthConstants.TOKEN_HEADER, "Bearer bad-token");
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(tokenAbilityProvider.getDefault()).thenReturn(tokenAbility);
        when(tokenAbility.parse("bad-token")).thenThrow(new RuntimeException("invalid token"));

        // Act
        boolean allowed = interceptor.preHandle(request, response, new Object());

        // Assert
        assertFalse(allowed);
        assertEquals(401, response.getStatus());
        assertNull(UserContextHolder.get());
        JsonNode body = new ObjectMapper().readTree(response.getContentAsString());
        assertEquals(UserServiceErrorCode.UNAUTHORIZED.getCode(), body.path("code").asInt());
    }

    @Test
    void shouldClearUserContextAfterCompletion() {
        // Arrange
        UserContextHolder.set(new UserContext(1L, 1L, "BUYER", "张三"));
        MockHttpServletRequest request = request("GET");
        MockHttpServletResponse response = new MockHttpServletResponse();

        // Act
        interceptor.afterCompletion(request, response, new Object(), null);

        // Assert
        assertNull(UserContextHolder.get());
    }

    private MockHttpServletRequest request(String method) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setMethod(method);
        return request;
    }
}
