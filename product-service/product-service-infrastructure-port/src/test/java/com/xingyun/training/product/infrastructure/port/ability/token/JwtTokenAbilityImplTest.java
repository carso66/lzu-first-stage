package com.xingyun.training.product.infrastructure.port.ability.token;

import com.xingyun.training.product.domain.ability.AbilityConstants;
import com.xingyun.training.product.domain.aggregate.account.valueobject.UserContext;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * <p> @description 验证 JWT 令牌签发、解析及异常凭证拒绝行为。
 *
 * @author : 李松岩
 * @date : 2026-12-17
 **/
class JwtTokenAbilityImplTest {

    private static final String SECRET = "training-user-service-secret-key-32bytes!!";

    /** 返回固定的 JWT 能力标识。 */
    @Test
    void returnsJwtProviderName() {
        // Arrange
        JwtTokenAbilityImpl ability = new JwtTokenAbilityImpl(SECRET, 120L);

        // Act
        String provider = ability.provider();

        // Assert
        assertEquals(AbilityConstants.JWT, provider);
    }

    /** 签发并解析完整用户上下文，保留账号与卖家 ID 差异。 */
    @Test
    void issuesAndParsesUserContext() {
        // Arrange
        JwtTokenAbilityImpl ability = new JwtTokenAbilityImpl(SECRET, 120L);
        UserContext expected = new UserContext(42L, 9L, "SELLER", "seller-demo");

        // Act
        String token = ability.issue(expected);
        UserContext actual = ability.parse(token);

        // Assert
        assertEquals(expected, actual);
    }

    /** 凭证中缺少 userId 时解析为空值。 */
    @Test
    void parsesTokenWithoutUserId() {
        // Arrange
        JwtTokenAbilityImpl ability = new JwtTokenAbilityImpl(SECRET, 120L);
        UserContext expected = new UserContext(42L, null, "SELLER", "seller-demo");

        // Act
        String token = ability.issue(expected);
        UserContext actual = ability.parse(token);

        // Assert
        assertEquals(42L, actual.getAccountId());
        assertNull(actual.getUserId());
        assertEquals("SELLER", actual.getRole());
        assertEquals("seller-demo", actual.getName());
    }

    /** 过期或被篡改的令牌在解析阶段抛出异常。 */
    @Test
    void rejectsExpiredOrTamperedToken() {
        // Arrange
        JwtTokenAbilityImpl expiredAbility = new JwtTokenAbilityImpl(SECRET, -1L);
        JwtTokenAbilityImpl validAbility = new JwtTokenAbilityImpl(SECRET, 120L);
        String expiredToken = expiredAbility.issue(new UserContext(42L, 9L, "SELLER", "seller-demo"));
        String validToken = validAbility.issue(new UserContext(42L, 9L, "SELLER", "seller-demo"));
        String tamperedToken = validToken + "x";

        // Act & Assert
        assertThrows(JwtException.class, () -> validAbility.parse(expiredToken));
        assertThrows(JwtException.class, () -> validAbility.parse(tamperedToken));
    }
}
