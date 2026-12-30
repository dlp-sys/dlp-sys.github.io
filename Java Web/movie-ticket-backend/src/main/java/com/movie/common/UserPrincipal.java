package com.movie.common;

import java.util.List;

/**
 * 当前登录用户身份信息（由 JWT 解析后写入 UserContext）
 * cinemaId 为管理员所属影院 ID，null 表示全域管理员
 */
public record UserPrincipal(Long userId, String username, List<String> roles, Long cinemaId) {

    public boolean isAdmin() {
        return roles != null && roles.contains("ADMIN");
    }

    /** 管理员影院维度：null 表示不限定影院 */
    public Long cinemaScope() {
        return cinemaId;
    }
}
