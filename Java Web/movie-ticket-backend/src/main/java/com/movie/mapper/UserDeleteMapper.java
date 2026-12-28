package com.movie.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 管理端用户删除专用 Mapper（引用校验 + 逻辑删除并释放唯一键）
 */
@Mapper
public interface UserDeleteMapper {

    /** 统计用户关联的交易/锁座/改签记录数，大于 0 时禁止删除 */
    Long countUserReferences(@Param("userId") Long userId);

    /** 逻辑删除用户，同时释放 uk_username 与 uk_phone 唯一键以便后续重新注册 */
    int softDeleteUser(@Param("id") Long id);

    /** 清理用户角色关联 */
    int deleteUserRoles(@Param("userId") Long userId);
}
