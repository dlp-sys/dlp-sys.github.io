package com.movie.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.movie.entity.Cinema;
import org.apache.ibatis.annotations.Mapper;

/**
 * 影院表 Mapper
 */
@Mapper
public interface CinemaMapper extends BaseMapper<Cinema> {
}
