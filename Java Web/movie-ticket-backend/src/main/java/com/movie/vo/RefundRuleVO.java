package com.movie.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 退票规则展示 VO
 */
@Data
public class RefundRuleVO {

    private Long id;
    private String ruleName;
    private Integer scopeType;
    private Long scopeId;
    private String scopeName;
    private Integer hoursBeforeStartMin;
    private Integer hoursBeforeStartMax;
    private Integer feeType;
    private BigDecimal feeValue;
    private BigDecimal feeRate;
    private BigDecimal minFee;
    private BigDecimal maxFee;
    private Integer refundable;
    private Integer changeable;
    private Integer changeHoursBefore;
    private Integer couponReturn;
    private Integer priority;
    private Integer status;
    private String feeText;
    private String hoursText;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
