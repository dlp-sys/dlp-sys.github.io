package com.movie.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import com.movie.vo.ScheduleVO;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 排片场次表 Mapper
 */
@Mapper
public interface ScheduleMapper {

    /**
     * 统计同一影厅在 [startTime, endTime) 区间内与待排场次重叠的有效场次数
     */
    Long countOverlap(@Param("hallId") Long hallId,
                      @Param("startTime") LocalDateTime startTime,
                      @Param("endTime") LocalDateTime endTime,
                      @Param("excludeId") Long excludeId);

    /**
     * 按日期、影院、电影、影厅查询场次并附带影片/影厅信息与余票数
     */
    List<ScheduleVO> selectScheduleVOs(@Param("movieId") Long movieId,
                                       @Param("cinemaId") Long cinemaId,
                                       @Param("hallId") Long hallId,
                                       @Param("date") LocalDate date,
                                       @Param("status") Integer status);

    /**
     * 已结束场次自动置为 3
     */
    int finishEndedSchedules();

    /**
     * 已到开场时间但未结束的场次置为 2
     */
    int markStartedSchedules();
}
