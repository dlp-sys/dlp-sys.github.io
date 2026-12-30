package com.movie.service;

import com.movie.common.PageResult;
import com.movie.query.PageQuery;
import com.movie.vo.UserVO;

/**
 * 管理员用户管理服务
 */
public interface SysUserService {

    PageResult<UserVO> pageUsers(PageQuery query, String keyword, Integer status);

    void updateStatus(Long userId, Integer status);

    /** 绑定管理员所属影院；cinemaId 为 null 表示解除绑定（恢复全域管理员） */
    void updateCinemaScope(Long userId, Long cinemaId);

    void deleteUser(Long userId);
}
