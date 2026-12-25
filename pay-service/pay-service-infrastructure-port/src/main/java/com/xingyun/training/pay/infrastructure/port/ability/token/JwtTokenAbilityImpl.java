package com.xingyun.training.pay.infrastructure.port.ability.token;

import com.xingyun.training.pay.domain.aggregate.account.valueobject.UserContext;
import com.xingyun.training.pay.domain.ability.token.TokenAbility;
import com.xingyun.training.pay.domain.ability.AbilityConstants;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * <p> @description JWT 实现：HS256 签发/解析。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
@Service
public class JwtTokenAbilityImpl implements TokenAbility {

    /** JWT 签名密钥 */
    private final SecretKey key;
    /** 凭证有效期，分钟 */
    private final long expireMinutes;

    /** 使用配置初始化 JWT 能力。 */
    public JwtTokenAbilityImpl(@Value("${app.jwt.secret}") String secret,
                           @Value("${app.jwt.expire-minutes:120}") long expireMinutes) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expireMinutes = expireMinutes;
    }

    /** 返回 JWT 实现标识。 */
    @Override
    public String provider() {
        return AbilityConstants.JWT;
    }

    /** 签发登录凭证。 */
    @Override
    public String issue(UserContext loginUser) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .subject(String.valueOf(loginUser.getAccountId()))
                .claim("userId", loginUser.getUserId())
                .claim("role", loginUser.getRole())
                .claim("name", loginUser.getName())
                .issuedAt(new Date(now))
                .expiration(new Date(now + expireMinutes * 60_000))
                .signWith(key)
                .compact();
    }

    /** 验证并解析登录凭证。 */
    @Override
    public UserContext parse(String token) {
        Claims claims = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
        Object userId = claims.get("userId");
        return new UserContext(Long.valueOf(claims.getSubject()),
                userId == null ? null : ((Number) userId).longValue(),
                claims.get("role", String.class),
                claims.get("name", String.class));
    }
}
