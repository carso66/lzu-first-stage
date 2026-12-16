package com.xingyun.training.product.infrastructure.security;

import com.xingyun.training.product.common.enums.user.UserTypeEnum;
import com.xingyun.training.product.common.model.LoginUser;
import com.xingyun.training.product.domain.service.TokenService;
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
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Service
public class JwtTokenService implements TokenService {

    private final SecretKey key;
    private final long expireMinutes;

    public JwtTokenService(@Value("${app.jwt.secret}") String secret,
                           @Value("${app.jwt.expire-minutes:120}") long expireMinutes) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expireMinutes = expireMinutes;
    }

    @Override
    public String issue(LoginUser loginUser) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .subject(String.valueOf(loginUser.getAccountId()))
                .claim("identityId", loginUser.getIdentityId())
                .claim("role", loginUser.getRole() == null ? null : loginUser.getRole().name())
                .claim("name", loginUser.getName())
                .issuedAt(new Date(now))
                .expiration(new Date(now + expireMinutes * 60_000))
                .signWith(key)
                .compact();
    }

    @Override
    public LoginUser parse(String token) {
        Claims claims = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
        Object identityId = claims.get("identityId");
        String roleValue = claims.get("role", String.class);
        return new LoginUser(Long.valueOf(claims.getSubject()),
                identityId == null ? null : ((Number) identityId).longValue(),
                roleValue == null ? null : UserTypeEnum.from(roleValue),
                claims.get("name", String.class));
    }
}
