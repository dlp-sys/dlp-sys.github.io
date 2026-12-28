package com.movie.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 电子票核验结果
 */
@Data
public class TicketVerifyVO implements Serializable {

    private Long ticketId;
    private String ticketNo;
    private String orderNo;
    private String movieName;
    private String cinemaName;
    private String hallName;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String seatCode;
    private String username;
    private LocalDateTime checkTime;
    /** 核验时的服务器当前时间（用于判断当前日期） */
    private LocalDateTime verifiedAt;
    /** 核验截止时间 */
    private LocalDateTime verifyDeadline;
}
