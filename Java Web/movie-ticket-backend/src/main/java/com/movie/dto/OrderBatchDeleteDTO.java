package com.movie.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 管理员批量删除订单请求参数
 */
@Data
public class OrderBatchDeleteDTO implements Serializable {

    @NotEmpty(message = "请至少选择一笔订单")
    private List<Long> orderIds;
}
