package com.movie.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 退票规则新增/编辑请求
 */
@Data
@Schema(description = "退票规则配置请求")
public class RefundRuleDTO {

    @NotBlank(message = "规则名称不能为空")
    @Size(max = 100, message = "规则名称不能超过 100 字")
    private String ruleName;

    @NotNull(message = "规则范围不能为空")
    @Min(value = 1, message = "规则范围须为 1~4")
    @Max(value = 4, message = "规则范围须为 1~4")
    private Integer scopeType;

    @NotNull(message = "范围对象ID不能为空")
    @Min(value = 0, message = "范围对象ID不能为负数")
    private Long scopeId;

    @NotNull(message = "距开场小时下限不能为空")
    @Min(value = 0, message = "距开场小时下限不能为负数")
    private Integer hoursBeforeStartMin;

    @NotNull(message = "距开场小时上限不能为空")
    @Min(value = 1, message = "距开场小时上限须大于 0")
    private Integer hoursBeforeStartMax;

    @NotNull(message = "手续费类型不能为空")
    @Min(value = 1, message = "手续费类型须为 1 或 2")
    @Max(value = 2, message = "手续费类型须为 1 或 2")
    private Integer feeType;

    @DecimalMin(value = "0", message = "固定手续费不能为负数")
    private BigDecimal feeValue;

    @DecimalMin(value = "0", message = "手续费比例不能为负数")
    @DecimalMax(value = "1", message = "手续费比例不能超过 1")
    private BigDecimal feeRate;

    @DecimalMin(value = "0", message = "最低手续费不能为负数")
    private BigDecimal minFee;

    @DecimalMin(value = "0", message = "最高手续费不能为负数")
    private BigDecimal maxFee;

    @NotNull(message = "是否允许退票不能为空")
    @Min(value = 0, message = "是否允许退票须为 0 或 1")
    @Max(value = 1, message = "是否允许退票须为 0 或 1")
    private Integer refundable;

    @NotNull(message = "是否允许改签不能为空")
    @Min(value = 0, message = "是否允许改签须为 0 或 1")
    @Max(value = 1, message = "是否允许改签须为 0 或 1")
    private Integer changeable;

    @Min(value = 0, message = "改签提前小时数不能为负数")
    private Integer changeHoursBefore;

    @Min(value = 0, message = "优惠券退回须为 0 或 1")
    @Max(value = 1, message = "优惠券退回须为 0 或 1")
    private Integer couponReturn;

    @Min(value = 0, message = "优先级不能为负数")
    @Max(value = 1000, message = "优先级不能超过 1000")
    private Integer priority;

    @Min(value = 0, message = "状态须为 0 或 1")
    @Max(value = 1, message = "状态须为 0 或 1")
    private Integer status;
}
