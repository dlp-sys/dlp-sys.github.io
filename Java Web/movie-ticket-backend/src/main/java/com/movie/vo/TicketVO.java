package com.movie.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 电子票核验管理视图
 */
@Data
public class TicketVO implements Serializable {

    private Long id;
    private String ticketNo;
    private Long orderId;
    private String orderNo;
    private Long orderItemId;
    private Long userId;
    private String username;
    private Long scheduleId;
    private Long seatId;
    private String seatCode;
    private String qrCode;

    /** 电子票状态：0-待出票，1-有效，2-已检票，3-已退票，4-已过期 */
    private Integer ticketStatus;

    private LocalDateTime checkTime;
    private LocalDateTime createTime;

    private Long movieId;
    private String movieName;
    private Long cinemaId;
    private String cinemaName;
    private Long hallId;
    private String hallName;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer scheduleStatus;

    /** 核验截止时间（场次结束时间 + 宽限分钟） */
    private LocalDateTime verifyDeadline;
    /** 当前日期是否已超过场次所在日期 */
    private Boolean datePassed;
    /** 是否已超过核验截止时间 */
    private Boolean overdue;
    /** 是否允许核验 */
    private Boolean verifiable;
    /** 不可核验原因 */
    private String verifyLockReason;
}
