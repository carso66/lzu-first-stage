package com.xingyun.training.user.infrastructure.port.ability.token;

import com.xingyun.training.user.domain.ability.AbilityConstants;
import com.xingyun.training.user.domain.aggregate.account.valueobject.UserContext;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * <p> @description 单元测试：JwtTokenAbilityImplTest，按 given/when/then 组织。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
class JwtTokenAbilityImplTest {

    private static final String SECRET = "training-user-service-secret-key-32bytes!!";

    private final JwtTokenAbilityImpl tokenAbility = new JwtTokenAbilityImpl(SECRET, 60);

    @Test
    void issueAndParse() {
        // Arrange: setup
        UserContext userContext = new UserContext(1L, 1L, "BUYER", "张三");

        // Act: run
        UserContext parsed = tokenAbility.parse(tokenAbility.issue(userContext));

        // Assert: verify（结果断言 + 交互验证）
        assertEquals(1L, parsed.getAccountId());
        assertEquals(1L, parsed.getUserId());
        assertEquals("BUYER", parsed.getRole());
        assertEquals("张三", parsed.getName());
    }

    @Test
    void shouldReportJwtProvider() {
        // Arrange & Act
        String provider = tokenAbility.provider();

        // Assert
        assertEquals(AbilityConstants.JWT, provider);
    }

    @Test
    void shouldRejectTamperedToken() {
        // Arrange
        String token = tokenAbility.issue(new UserContext(1L, 1L, "BUYER", "张三"));
        String tampered = token + "x";

        // Act & Assert
        assertThrows(JwtException.class, () -> tokenAbility.parse(tampered));
    }

    @Test
    void shouldRejectExpiredToken() {
        // Arrange
        JwtTokenAbilityImpl expiredAbility = new JwtTokenAbilityImpl(SECRET, -1);
        String expiredToken = expiredAbility.issue(new UserContext(1L, 1L, "BUYER", "张三"));

        // Act & Assert
        assertThrows(ExpiredJwtException.class, () -> tokenAbility.parse(expiredToken));
    }
}
