package com.movie.vo;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 单个座位在指定场次中的状态视图
 */
@Data
public class SeatVO implements Serializable {

    private Long seatId;
    private String seatCode;
    private Integer rowNo;
    private Integer columnNo;

    /** 座位类型：0-普通座，1-情侣座，2-VIP座 */
    private Integer seatType;

    /** 座位状态：0-可选，1-已锁定，2-已售出，3-已退票，4-维修或不可售 */
    private Integer status;

    private LocalDateTime lockExpireTime;

    /** 锁座用户ID（仅服务端计算是否本人锁座，不返回前端） */
    @JsonIgnore
    private Long lockUserId;

    /** 占用订单ID（仅服务端识别锁座来源，不返回前端） */
    @JsonIgnore
    private Long orderId;

    /** 是否为当前登录用户临时锁定的座位 */
    private Boolean mine;

    /** 座位不可选/被锁定的具体原因（前端悬停或点击时展示） */
    private String lockReason;
}
