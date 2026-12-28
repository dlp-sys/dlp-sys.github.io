package com.movie.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 退款记录表 refund_record
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("refund_record")
public class RefundRecord extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String refundNo;
    private String orderNo;
    private Long userId;
    /** 实际退款额 = 可退基数 - 手续费 */
    private BigDecimal amount;
    /** 退票手续费，单位：元 */
    private BigDecimal fee;
    /** 可退基数（未扣手续费前的订单可退金额） */
    private BigDecimal expectedAmount;
    private String refundReason;

    /** 退款状态：0-待审核，1-审核通过（已退款），2-审核拒绝，3-退款失败 */
    private Integer refundStatus;

    private Long auditUserId;
    private LocalDateTime auditTime;
}
