package com.canting.common.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.List;

/**
 * JWT 签发 / 解析：HS256，claims: sub=userId, role, storeIds, regionIds, exp=12h（可配）。
 */
@Service
public class JwtService {

    private final SecretKey key;
    private final long expireHours;

    public JwtService(@Value("${app.jwt.secret}") String secret,
                      @Value("${app.jwt.expire-hours:12}") long expireHours) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expireHours = expireHours;
    }

    public String issue(Long userId, String role, List<Long> storeIds, List<String> regionIds) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("role", role)
                .claim("storeIds", storeIds == null ? List.of() : storeIds)
                .claim("regionIds", regionIds == null ? List.of() : regionIds)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(expireHours, ChronoUnit.HOURS)))
                .signWith(key)
                .compact();
    }

    /**
     * 解析 token 并转成 CurrentUser；签名错误 / 过期 / 格式错误会抛 JwtException / IllegalArgumentException。
     */
    public CurrentUser parse(String token) {
        Claims claims = Jwts.parser().verifyWith(key).build()
                .parseSignedClaims(token).getPayload();
        Long userId = Long.valueOf(claims.getSubject());
        String role = claims.get("role", String.class);
        return new CurrentUser(userId, role, toLongList(claims.get("storeIds")), toStringList(claims.get("regionIds")));
    }

    private static List<String> toStringList(Object raw) {
        List<String> out = new ArrayList<>();
        if (raw instanceof Collection<?> c) {
            for (Object o : c) {
                if (o != null) {
                    out.add(o.toString());
                }
            }
        }
        return out;
    }

    private static List<Long> toLongList(Object raw) {
        List<Long> out = new ArrayList<>();
        if (raw instanceof Collection<?> c) {
            for (Object o : c) {
                if (o instanceof Number n) {
                    out.add(n.longValue());
                } else if (o != null) {
                    out.add(Long.valueOf(o.toString()));
                }
            }
        }
        return out;
    }
}
