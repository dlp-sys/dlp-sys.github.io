package com.movie.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 退票规则与手续费配置表 refund_rule
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("refund_rule")
public class RefundRule extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 规则名称 */
    private String ruleName;

    /** 规则范围：1-全局，2-影院，3-电影，4-场次 */
    private Integer scopeType;

    /** 范围对象ID，全局规则为 0 */
    private Long scopeId;

    /** 距开场小时数区间下限（不含） */
    private Integer hoursBeforeStartMin;

    /** 距开场小时数区间上限（含） */
    private Integer hoursBeforeStartMax;

    /** 手续费类型：1-固定金额，2-按票价比例 */
    private Integer feeType;

    /** 固定手续费金额，单位：元 */
    private BigDecimal feeValue;

    /** 手续费比例，0.0500 表示票价的 5% */
    private BigDecimal feeRate;

    /** 最低手续费，单位：元 */
    private BigDecimal minFee;

    /** 最高手续费上限，单位：元，为空或 0 表示不限 */
    private BigDecimal maxFee;

    /** 是否允许退票：0-否，1-是 */
    private Integer refundable;

    /** 是否允许改签：0-否，1-是 */
    private Integer changeable;

    /** 开场前多少小时仍允许改签 */
    private Integer changeHoursBefore;

    /** 退票后优惠券是否退回：0-作废，1-退回 */
    private Integer couponReturn;

    /** 规则优先级，数值越大越优先 */
    private Integer priority;

    /** 状态：0-禁用，1-启用 */
    private Integer status;
}
