package com.movie.service;

import com.movie.common.PageResult;
import com.movie.dto.ScheduleSaveDTO;
import com.movie.dto.ScheduleStatusDTO;
import com.movie.query.PageQuery;
import com.movie.vo.AdminScheduleVO;
import com.movie.vo.ScheduleOptionsVO;

import java.time.LocalDate;

/**
 * 管理端排片场次服务
 */
public interface AdminScheduleService {

    PageResult<AdminScheduleVO> pageSchedules(PageQuery query, Long movieId, Long cinemaId, Long hallId,
                                              LocalDate dateFrom, LocalDate dateTo,
                                              Integer status, Integer saleStatus);

    ScheduleOptionsVO getOptions();

    AdminScheduleVO getDetail(Long id);

    AdminScheduleVO getImpact(Long id);

    /** 查询场次所属影院 ID（用于影院维度权限校验） */
    Long getScheduleCinemaId(Long id);

    AdminScheduleVO createSchedule(ScheduleSaveDTO dto);

    AdminScheduleVO updateSchedule(Long id, ScheduleSaveDTO dto);

    AdminScheduleVO updateStatus(Long id, ScheduleStatusDTO dto);

    void deleteSchedule(Long id);
}
