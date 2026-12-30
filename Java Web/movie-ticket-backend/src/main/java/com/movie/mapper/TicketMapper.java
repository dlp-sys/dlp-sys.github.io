package com.movie.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.movie.entity.Ticket;
import com.movie.vo.TicketVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 电子票核验与自动过期 Mapper
 */
@Mapper
public interface TicketMapper extends BaseMapper<Ticket> {

    List<TicketVO> pageTickets(@Param("keyword") String keyword,
                               @Param("status") Integer status,
                               @Param("scheduleId") Long scheduleId,
                               @Param("date") LocalDate date,
                               @Param("verifiableOnly") boolean verifiableOnly,
                               @Param("now") LocalDateTime now,
                               @Param("graceMinutes") int graceMinutes,
                               @Param("offset") Integer offset,
                               @Param("size") Integer size,
                               @Param("cinemaId") Long cinemaId);

    Long countTickets(@Param("keyword") String keyword,
                      @Param("status") Integer status,
                      @Param("scheduleId") Long scheduleId,
                      @Param("date") LocalDate date,
                      @Param("verifiableOnly") boolean verifiableOnly,
                      @Param("now") LocalDateTime now,
                      @Param("graceMinutes") int graceMinutes,
                      @Param("cinemaId") Long cinemaId);

    TicketVO selectTicketVOById(@Param("id") Long id,
                                @Param("now") LocalDateTime now,
                                @Param("graceMinutes") int graceMinutes);

    TicketVO selectTicketVOByCode(@Param("code") String code,
                                  @Param("now") LocalDateTime now,
                                  @Param("graceMinutes") int graceMinutes);

    /** 按票状态统计张数；cinemaId 非空时仅统计该影院场次的电子票 */
    List<Map<String, Object>> countByStatus(@Param("cinemaId") Long cinemaId);

    /** 批量将已超出核验截止时间、仍未核验的有效票置为已过期(4) */
    int expireOverdueTickets(@Param("now") LocalDateTime now,
                             @Param("graceMinutes") int graceMinutes);

    /** 单张票超时置为已过期(4) */
    int expireTicketById(@Param("id") Long id, @Param("now") LocalDateTime now);

    /** CAS 核验：仅允许将有效票(1)置为已检票(2)，防止并发重复核验 */
    int verifyTicket(@Param("id") Long id, @Param("now") LocalDateTime now,
                     @Param("cinemaId") Long cinemaId);
}
