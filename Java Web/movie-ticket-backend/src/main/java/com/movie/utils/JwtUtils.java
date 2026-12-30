package com.movie.utils;

import com.movie.config.JwtProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtBuilder;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;

/**
 * JWT 生成与解析工具（jjwt 0.12.x）
 */
@Component
public class JwtUtils {

    private final JwtProperties properties;
    private final SecretKey secretKey;

    public JwtUtils(JwtProperties properties) {
        this.properties = properties;
        this.secretKey = Keys.hmacShaKeyFor(properties.getSecret().getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 生成访问令牌，subject 存用户 ID，claims 中携带用户名、角色列表与管理员影院 ID
     * cinemaId 为 null（全域管理员）时不写入该 claim
     */
    public String generateToken(Long userId, String username, List<String> roles, Long cinemaId) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + properties.getExpirationSeconds() * 1000);
        JwtBuilder builder = Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("username", username)
                .claim("roles", roles)
                .issuedAt(now)
                .expiration(expiry)
                .signWith(secretKey);
        // 全域管理员（未绑定影院）不写入 cinemaId claim
        if (cinemaId != null) {
            builder.claim("cinemaId", cinemaId);
        }
        return builder.compact();
    }

    /**
     * 解析并校验签名与过期时间，失败时抛出 JwtException
     */
    public Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public boolean isTokenValid(String token) {
        try {
            parseClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    public Long getUserId(Claims claims) {
        return Long.valueOf(claims.getSubject());
    }

    public String getUsername(Claims claims) {
        return claims.get("username", String.class);
    }

    @SuppressWarnings("unchecked")
    public List<String> getRoles(Claims claims) {
        Object roles = claims.get("roles");
        if (roles instanceof List<?> list) {
            return list.stream().map(String::valueOf).toList();
        }
        return List.of();
    }

    /**
     * 解析管理员影院 ID：老令牌或无绑定管理员不含该 claim，返回 null（全域管理员）
     */
    public Long getCinemaId(Claims claims) {
        Object value = claims.get("cinemaId");
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        String text = String.valueOf(value).trim();
        return text.isEmpty() ? null : Long.valueOf(text);
    }

    /**
     * 从请求头中剥离 Bearer 前缀
     */
    public String resolveToken(String headerValue) {
        String prefix = properties.getPrefix();
        if (headerValue == null || headerValue.isBlank()) {
            return null;
        }
        if (prefix != null && !prefix.isBlank() && headerValue.startsWith(prefix)) {
            return headerValue.substring(prefix.length()).trim();
        }
        return headerValue.trim();
    }
}
