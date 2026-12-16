package com.xingyun.training.product.infrastructure.port.ability.token;

import com.xingyun.training.product.common.domain.constants.AuthConstants;
import com.xingyun.training.product.domain.ability.AbilityConstants;
import com.xingyun.training.product.domain.ability.token.TokenAbility;
import com.xingyun.training.product.domain.aggregate.account.valueobject.UserContext;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Date;
import javax.crypto.SecretKey;

/**
 * <p> @description JWT TokenAbility 实现：HS256 签发/解析。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
@Service
public class JwtTokenAbilityImpl implements TokenAbility {

    /** HMAC 密钥 */
    private final SecretKey key;
    /** token 有效期（分钟） */
    private final long expireMinutes;

    /** 从服务配置加载令牌参数。 */
    public JwtTokenAbilityImpl(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.expire-minutes:" + AuthConstants.DEFAULT_EXPIRE_MINUTES + "}") long expireMinutes) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expireMinutes = expireMinutes;
    }

    /**
     * ability 实现标识：jwt。
     */
    @Override
    public String provider() {
        return AbilityConstants.JWT;
    }

    /**
     * 签发 JWT：subject=accountId，claims 带 userId/role/name/exp。
     */
    @Override
    public String issue(UserContext userContext) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .subject(String.valueOf(userContext.getAccountId()))
                .claim(AuthConstants.CLAIM_USER_ID, userContext.getUserId())
                .claim(AuthConstants.CLAIM_ROLE, userContext.getRole())
                .claim(AuthConstants.CLAIM_NAME, userContext.getName())
                .issuedAt(new Date(now))
                .expiration(new Date(now + Duration.ofMinutes(expireMinutes).toMillis()))
                .signWith(key)
                .compact();
    }

    /**
     * 解析并校验 JWT；签名/过期不合法会抛异常，由拦截器转 401。
     */
    @Override
    public UserContext parse(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
        Object userId = claims.get(AuthConstants.CLAIM_USER_ID);
        return new UserContext(
                Long.valueOf(claims.getSubject()),
                userId == null ? null : ((Number) userId).longValue(),
                claims.get(AuthConstants.CLAIM_ROLE, String.class),
                claims.get(AuthConstants.CLAIM_NAME, String.class)
        );
    }
}
