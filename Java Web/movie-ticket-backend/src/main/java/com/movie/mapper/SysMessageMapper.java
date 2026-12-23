package com.movie.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.movie.entity.SysMessage;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户消息通知表 Mapper
 */
@Mapper
public interface SysMessageMapper extends BaseMapper<SysMessage> {
}
