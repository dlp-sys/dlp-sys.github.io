package com.movie.utils;

import com.movie.config.JwtProperties;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

/**
 * JWT 生成与解析单元测试（不依赖数据库与 Spring 容器）
 */
class JwtUtilsTest {

    private JwtUtils jwtUtils;

    @BeforeEach
    void setUp() {
        JwtProperties properties = new JwtProperties();
        properties.setSecret("movie-ticket-unit-test-secret-key-at-least-32-bytes");
        properties.setExpirationSeconds(3600);
        properties.setPrefix("Bearer ");
        jwtUtils = new JwtUtils(properties);
    }

    @Test
    void generateAndParseToken() {
        String token = jwtUtils.generateToken(1L, "admin", List.of("ADMIN"), 2L);
        Assertions.assertTrue(jwtUtils.isTokenValid(token));

        Claims claims = jwtUtils.parseClaims(token);
        Assertions.assertEquals(1L, jwtUtils.getUserId(claims));
        Assertions.assertEquals("admin", jwtUtils.getUsername(claims));
        Assertions.assertEquals(List.of("ADMIN"), jwtUtils.getRoles(claims));
        Assertions.assertEquals(2L, jwtUtils.getCinemaId(claims));
    }

    @Test
    void globalAdminTokenWithoutCinemaClaim() {
        // 全域管理员（cinemaId 为 null）不写入 cinemaId claim，解析时兼容缺失
        String token = jwtUtils.generateToken(1L, "admin", List.of("ADMIN"), null);
        Claims claims = jwtUtils.parseClaims(token);
        Assertions.assertNull(jwtUtils.getCinemaId(claims));
    }

    @Test
    void resolveBearerPrefix() {
        Assertions.assertEquals("abc.def.ghi", jwtUtils.resolveToken("Bearer abc.def.ghi"));
        Assertions.assertNull(jwtUtils.resolveToken(null));
    }

    @Test
    void invalidTokenShouldBeRejected() {
        Assertions.assertFalse(jwtUtils.isTokenValid("invalid.jwt.token"));
        Assertions.assertThrows(io.jsonwebtoken.JwtException.class, () -> jwtUtils.parseClaims("invalid.jwt.token"));
    }
}
