package com.movie.task;

import com.movie.mapper.ScheduleMapper;
import com.movie.mapper.ScheduleSeatMapper;
import com.movie.service.AdminMovieService;
import com.movie.service.OrderService;
import com.movie.service.TicketService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 定时任务：释放超时锁座、取消超时未支付订单、推进场次状态
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderTimeoutTask {

    private final ScheduleSeatMapper scheduleSeatMapper;
    private final OrderService orderService;
    private final ScheduleMapper scheduleMapper;
    private final TicketService ticketService;
    private final AdminMovieService adminMovieService;

    @Scheduled(fixedDelay = 60000, initialDelay = 10000)
    public void releaseExpiredLocks() {
        int released = scheduleSeatMapper.releaseExpiredLocks();
        if (released > 0) {
            log.info("已释放超时临时锁座: {} 个", released);
        }
    }

    @Scheduled(fixedDelay = 60000, initialDelay = 15000)
    public void cancelExpiredOrders() {
        int cancelled = orderService.cancelExpiredOrders();
        if (cancelled > 0) {
            log.info("已取消超时未支付订单: {} 笔", cancelled);
        }
    }

    @Scheduled(fixedDelay = 300000, initialDelay = 20000)
    public void refreshScheduleStatus() {
        int ended = scheduleMapper.finishEndedSchedules();
        int started = scheduleMapper.markStartedSchedules();
        if (ended > 0 || started > 0) {
            log.info("场次状态更新: 已开场 {} 个, 已结束 {} 个", started, ended);
        }
    }

    /** 按当前日期时间自动过期超时未核验的电子票 */
    @Scheduled(fixedDelay = 60000, initialDelay = 25000)
    public void expireOverdueTickets() {
        int expired = ticketService.expireOverdueTickets();
        if (expired > 0) {
            log.info("超时未核验电子票自动过期: {} 张", expired);
        }
    }

    /** 上映日期已过的电影自动下映并停售未结束排片 */
    @Scheduled(fixedDelay = 300000, initialDelay = 30000)
    public void closeExpiredMovies() {
        int closed = adminMovieService.closeExpiredMovies();
        if (closed > 0) {
            log.info("上映日期已过的电影自动下映: {} 部", closed);
        }
    }
}
