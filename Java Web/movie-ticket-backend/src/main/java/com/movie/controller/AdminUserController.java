package com.movie.controller;

import com.movie.common.PageResult;
import com.movie.common.Result;
import com.movie.query.PageQuery;
import com.movie.service.SysUserService;
import com.movie.utils.SecurityUtils;
import com.movie.vo.UserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理员用户管理接口（/api/admin/** 由 JwtInterceptor 强制校验 ADMIN 角色）
 */
@Tag(name = "管理员-用户管理")
@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
public class AdminUserController {

    private final SysUserService sysUserService;

    @Operation(summary = "分页查询用户")
    @GetMapping
    public Result<PageResult<UserVO>> pageUsers(@Valid PageQuery query,
                                                @RequestParam(required = false) String keyword,
                                                @RequestParam(required = false) Integer status) {
        SecurityUtils.requireAdmin();
        return Result.success(sysUserService.pageUsers(query, keyword, status));
    }

    @Operation(summary = "启用或禁用账号")
    @PutMapping("/{id}/status")
    public Result<Object> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        SecurityUtils.requireAdmin();
        SecurityUtils.requireGlobalAdmin();
        sysUserService.updateStatus(id, status);
        return Result.success();
    }

    @Operation(summary = "绑定/解绑管理员所属影院（cinemaId 为空表示解除绑定，仅全域管理员可操作）")
    @PutMapping("/{id}/cinema")
    public Result<Object> updateCinemaScope(@PathVariable Long id,
                                           @RequestParam(required = false) Long cinemaId) {
        SecurityUtils.requireAdmin();
        SecurityUtils.requireGlobalAdmin();
        sysUserService.updateCinemaScope(id, cinemaId);
        return Result.success();
    }

    @Operation(summary = "删除用户（存在交易引用或管理员账号时拒绝）")
    @DeleteMapping("/{id}")
    public Result<Object> deleteUser(@PathVariable Long id) {
        SecurityUtils.requireAdmin();
        SecurityUtils.requireGlobalAdmin();
        sysUserService.deleteUser(id);
        return Result.success();
    }
}
