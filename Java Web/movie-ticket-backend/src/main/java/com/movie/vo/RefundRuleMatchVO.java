package com.movie.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 退票规则命中与手续费试算结果
 */
@Data
public class RefundRuleMatchVO {

    /** 是否命中启用的退票规则 */
    private boolean matched;

    private Long ruleId;
    private String ruleName;
    private Integer scopeType;
    private String scopeName;

    /** 距开场小时数 */
    private BigDecimal hoursBeforeStart;

    /** 可退基数（订单实付 - 已退金额） */
    private BigDecimal baseAmount;

    /** 手续费 */
    private BigDecimal fee;

    /** 实际退款额 = 可退基数 - 手续费 */
    private BigDecimal refundAmount;

    private Integer refundable;
    private Integer changeable;
    private Integer changeHoursBefore;
    private Integer couponReturn;

    /** 未命中或不允许退票时的说明 */
    private String reason;
}
