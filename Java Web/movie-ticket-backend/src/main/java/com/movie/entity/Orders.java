package com.movie.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单主表 orders
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("orders")
public class Orders extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String orderNo;
    private Long userId;
    private Long scheduleId;
    private BigDecimal totalAmount;
    private BigDecimal payAmount;
    private BigDecimal refundAmount;

    /** 订单状态：1-待支付，2-已支付，3-已取消，4-已退票，5-已完成 */
    private Integer orderStatus;

    /** 支付状态：0-未支付，1-已支付，2-已退款，3-部分退款 */
    private Integer payStatus;

    private LocalDateTime payTime;
    private LocalDateTime cancelTime;
    private LocalDateTime expireTime;
    private LocalDateTime refundTime;
    private String remark;
}
