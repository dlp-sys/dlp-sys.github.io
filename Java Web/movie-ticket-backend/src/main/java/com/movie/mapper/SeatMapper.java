package com.movie.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.movie.entity.Seat;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 座位表 Mapper
 */
@Mapper
public interface SeatMapper extends BaseMapper<Seat> {

    /** 新增影厅时批量生成座位矩阵 */
    int batchInsertSeats(@Param("list") List<Seat> seats);

    /** 按影厅查询座位矩阵（只读预览，A3 座位管理复用） */
    List<Seat> selectMatrix(@Param("hallId") Long hallId);

    Long countByHall(@Param("hallId") Long hallId);

    /** 物理删除影厅时的从属座位清理（仅限零场次引用） */
    int physicalDeleteByHall(@Param("hallId") Long hallId);
}
