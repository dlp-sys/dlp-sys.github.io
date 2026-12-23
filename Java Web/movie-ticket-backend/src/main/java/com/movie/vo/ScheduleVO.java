package com.movie.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 场次列表视图（含电影、影院、影厅名称与余票统计）
 */
@Data
public class ScheduleVO implements Serializable {

    private Long id;
    private Long movieId;
    private String movieName;
    private String posterUrl;
    private Integer duration;
    private Long cinemaId;
    private String cinemaName;
    private Long hallId;
    private String hallName;
    private String seatType;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private BigDecimal price;

    /** 场次状态：1-售票中，2-已开场（停止售票），3-已结束，4-已取消 */
    private Integer status;

    private Integer availableSeats;
    private Integer totalSeats;
}
