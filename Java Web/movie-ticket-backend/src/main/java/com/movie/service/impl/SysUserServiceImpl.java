package com.movie.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.movie.common.PageResult;
import com.movie.entity.SysUser;
import com.movie.enums.ResultCode;
import com.movie.exception.BusinessException;
import com.movie.mapper.CinemaMapper;
import com.movie.mapper.SysUserMapper;
import com.movie.mapper.SysUserRoleMapper;
import com.movie.mapper.UserDeleteMapper;
import com.movie.query.PageQuery;
import com.movie.service.SysUserService;
import com.movie.utils.SecurityUtils;
import com.movie.vo.UserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 管理员用户管理服务实现
 */
@Service
@RequiredArgsConstructor
public class SysUserServiceImpl implements SysUserService {

    private final SysUserMapper userMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final UserDeleteMapper userDeleteMapper;
    private final CinemaMapper cinemaMapper;

    @Override
    public PageResult<UserVO> pageUsers(PageQuery query, String keyword, Integer status) {
        IPage<SysUser> page = userMapper.selectPage(
                new Page<>(query.getPageNum(), query.getPageSize()),
                Wrappers.<SysUser>lambdaQuery()
                        .and(StringUtils.hasText(keyword), w -> w
                                .like(SysUser::getUsername, keyword)
                                .or().like(SysUser::getPhone, keyword)
                                .or().like(SysUser::getNickname, keyword))
                        .eq(status != null, SysUser::getStatus, status)
                        .orderByDesc(SysUser::getCreateTime)
        );

        List<UserVO> records = page.getRecords().stream().map(user -> {
            UserVO vo = new UserVO();
            vo.setId(user.getId());
            vo.setUsername(user.getUsername());
            vo.setPhone(user.getPhone());
            vo.setEmail(user.getEmail());
            vo.setNickname(user.getNickname());
            vo.setAvatar(user.getAvatar());
            vo.setGender(user.getGender());
            vo.setStatus(user.getStatus());
            vo.setCinemaId(user.getCinemaId());
            vo.setRoles(userRoleMapper.selectRoleCodesByUserId(user.getId()));
            vo.setCreateTime(user.getCreateTime());
            return vo;
        }).toList();

        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long userId, Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "账号状态只能为 0-禁用 或 1-正常");
        }
        if (userId.equals(SecurityUtils.getUserId()) && status == 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "不能禁用当前登录账号");
        }
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
        }
        SysUser update = new SysUser();
        update.setId(userId);
        update.setStatus(status);
        userMapper.updateById(update);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateCinemaScope(Long userId, Long cinemaId) {
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
        }
        if (cinemaId != null && cinemaMapper.selectById(cinemaId) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "指定的影院不存在");
        }
        // 使用 UpdateWrapper 显式 set，cinemaId 为 null 时可正常写回 NULL（解除绑定）
        userMapper.update(null, Wrappers.<SysUser>lambdaUpdate()
                .eq(SysUser::getId, userId)
                .set(SysUser::getCinemaId, cinemaId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteUser(Long userId) {
        if (userId.equals(SecurityUtils.getUserId())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "不能删除当前登录账号");
        }
        SysUser user = userMapper.selectById(userId);
        if (user == null || !Integer.valueOf(0).equals(user.getDeleted())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
        }
        List<String> roles = userRoleMapper.selectRoleCodesByUserId(userId);
        if (roles != null && roles.contains("ADMIN")) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "管理员账号不可删除，请改用禁用账号");
        }
        Long refs = userDeleteMapper.countUserReferences(userId);
        if (refs != null && refs > 0) {
            throw new BusinessException(ResultCode.CONFLICT,
                    "该用户存在订单、支付、改签或锁座记录，不可删除；如需停止使用请禁用账号");
        }
        userDeleteMapper.deleteUserRoles(userId);
        if (userDeleteMapper.softDeleteUser(userId) <= 0) {
            throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
        }
    }
}
