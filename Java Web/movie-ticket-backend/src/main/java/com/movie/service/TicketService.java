package com.movie.service;

import com.movie.common.PageResult;
import com.movie.vo.TicketVO;
import com.movie.vo.TicketVerifyVO;

import java.time.LocalDate;
import java.util.Map;

/**
 * 电子票核验与自动过期服务
 */
public interface TicketService {

    /** 分页查询电子票（查询前按当前日期时间自动过期超时未核验票；verifiableOnly=true 仅返回可核验票） */
    PageResult<TicketVO> pageAdminTickets(String keyword, Integer status, Long scheduleId,
                                          LocalDate date, Boolean verifiableOnly, Integer pageNum, Integer pageSize);

    /** 电子票详情 */
    TicketVO getAdminTicket(Long id);

    /** 电子票状态统计 */
    Map<String, Object> getStats();

    /** 按核销码/二维码内容核验电子票 */
    TicketVerifyVO verify(String code);

    /** 按电子票 ID 核验 */
    TicketVerifyVO verifyById(Long id);

    /** 扫描并自动过期所有超时未核验的有效票，返回本次过期张数 */
    int expireOverdueTickets();
}
