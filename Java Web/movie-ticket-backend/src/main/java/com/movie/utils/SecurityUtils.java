package com.movie.utils;

import com.movie.common.UserContext;
import com.movie.common.UserPrincipal;
import com.movie.enums.ResultCode;
import com.movie.exception.BusinessException;

/**
 * 安全上下文工具：获取当前登录用户并校验管理员角色
 */
public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static UserPrincipal getPrincipal() {
        UserPrincipal principal = UserContext.get();
        if (principal == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        return principal;
    }

    public static Long getUserId() {
        return getPrincipal().userId();
    }

    public static String getUsername() {
        return getPrincipal().username();
    }

    public static void requireAdmin() {
        if (!getPrincipal().isAdmin()) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
    }

    /** 当前管理员所属影院 ID；返回 null 表示全域管理员 */
    public static Long getCinemaId() {
        return getPrincipal().cinemaScope();
    }

    /** 危险批量操作仅限全域管理员（未绑定影院的管理员） */
    public static void requireGlobalAdmin() {
        if (getCinemaId() != null) {
            throw new BusinessException(ResultCode.FORBIDDEN, "仅全域管理员可执行该操作");
        }
    }

    /**
     * 影院管理员只能操作自己影院的数据：目标影院与所属影院不一致时拒绝
     * 全域管理员（cinemaId 为 null）不受限制
     */
    public static void requireCinema(Long targetCinemaId) {
        Long scope = getCinemaId();
        if (scope != null && !scope.equals(targetCinemaId)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权操作其他影院的数据");
        }
    }
}
