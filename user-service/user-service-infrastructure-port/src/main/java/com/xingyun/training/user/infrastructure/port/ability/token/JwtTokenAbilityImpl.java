package com.xingyun.training.user.infrastructure.port.ability.token;

import com.xingyun.training.user.common.domain.constants.AuthConstants;
import com.xingyun.training.user.common.enums.account.UserTypeEnum;
import com.xingyun.training.user.domain.ability.AbilityConstants;
import com.xingyun.training.user.domain.ability.token.TokenAbility;
import com.xingyun.training.user.domain.aggregate.account.valueobject.UserContext;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Date;

/**
 * <p> @description JWT TokenAbility 实现：HS256 签发/解析。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Service
public class JwtTokenAbilityImpl implements TokenAbility {

    /** HMAC 密钥 */
    private final SecretKey key;
    /** token 有效期（分钟） */
    private final long expireMinutes;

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
     * 签发 JWT：subject=accountId，claims 带 identityId/role/name/exp。
     */
    @Override
    public String issue(UserContext userContext) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .subject(String.valueOf(userContext.getAccountId()))
                .claim(AuthConstants.CLAIM_IDENTITY_ID, userContext.getIdentityId())
                .claim(AuthConstants.CLAIM_ROLE,
                        userContext.getRole() == null ? null : userContext.getRole().name())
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
        Object identityId = claims.get(AuthConstants.CLAIM_IDENTITY_ID);
        String roleValue = claims.get(AuthConstants.CLAIM_ROLE, String.class);
        return new UserContext(
                Long.valueOf(claims.getSubject()),
                identityId == null ? null : ((Number) identityId).longValue(),
                roleValue == null ? null : UserTypeEnum.from(roleValue),
                claims.get(AuthConstants.CLAIM_NAME, String.class)
        );
    }
}
