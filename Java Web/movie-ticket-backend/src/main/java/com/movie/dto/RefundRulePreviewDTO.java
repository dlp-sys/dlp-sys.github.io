package com.movie.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 退票费用试算请求：二选一传 orderNo 或 scheduleId + ticketPrice
 */
@Data
@Schema(description = "退票费用试算请求")
public class RefundRulePreviewDTO {

    private String orderNo;
    private Long scheduleId;

    @DecimalMin(value = "0", message = "票价不能为负数")
    private BigDecimal ticketPrice;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime startTime;
}
