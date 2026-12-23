package com.movie.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.movie.entity.Hall;
import org.apache.ibatis.annotations.Mapper;

/**
 * 影厅表 Mapper
 */
@Mapper
public interface HallMapper extends BaseMapper<Hall> {
}
