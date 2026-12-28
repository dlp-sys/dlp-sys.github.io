package com.movie.vo;

import com.movie.entity.OrderItem;
import com.movie.entity.PaymentRecord;
import com.movie.entity.Ticket;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 订单详情视图（含明细、支付记录与电子票）
 */
@Data
public class OrderVO implements Serializable {

    private Long id;
    private String orderNo;
    private Long userId;
    private Long scheduleId;
    private Long movieId;
    private String movieName;
    private String posterUrl;
    private String cinemaName;
    private String hallName;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private BigDecimal totalAmount;
    private BigDecimal originalAmount;
    private BigDecimal payAmount;
    private BigDecimal refundAmount;
    private BigDecimal discountAmount;
    private Long couponId;
    private Long userCouponId;
    /** 优惠券名称（仅用于展示） */
    private String couponName;
    private Integer orderStatus;
    /** 是否按场次放映时间或支付时限判定为过期（展示态，不改变数据库原状态与财务记录） */
    private Boolean expired;
    /** 订单过期原因（场次已结束 / 支付超时等） */
    private String expireReason;
    /** 管理员是否允许删除该订单（展示态，与批量删除校验口径一致） */
    private Boolean deletable;
    /** 不允许删除时的原因说明 */
    private String deleteLockReason;
    private Integer payStatus;
    private LocalDateTime payTime;
    private LocalDateTime cancelTime;
    private LocalDateTime expireTime;
    private LocalDateTime refundTime;
    private String remark;
    private LocalDateTime createTime;

    private List<OrderItem> items;
    private List<Ticket> tickets;
    private PaymentRecord payment;
}
