package com.movie.controller;

import com.movie.common.PageResult;
import com.movie.common.Result;
import com.movie.dto.OrderBatchDeleteDTO;
import com.movie.query.PageQuery;
import com.movie.service.OrderService;
import com.movie.utils.SecurityUtils;
import com.movie.vo.OrderVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 管理员订单查询接口
 */
@Tag(name = "管理员-订单管理")
@RestController
@RequestMapping("/api/admin/orders")
@RequiredArgsConstructor
public class AdminOrderController {

    private final OrderService orderService;

    @Operation(summary = "分页查询全部订单（expiredOnly=true 仅返回按放映时间/支付时限判定的过期订单）")
    @GetMapping
    public Result<PageResult<OrderVO>> pageOrders(@Valid PageQuery query,
                                                  @RequestParam(required = false) Integer orderStatus,
                                                  @RequestParam(required = false, defaultValue = "false") Boolean expiredOnly) {
        SecurityUtils.requireAdmin();
        return Result.success(orderService.pageAllOrders(query, orderStatus, expiredOnly));
    }

    @Operation(summary = "查询订单详情（含支付记录、电子票与退款明细）")
    @GetMapping("/{orderNo}")
    public Result<OrderVO> getOrderDetail(@PathVariable String orderNo) {
        SecurityUtils.requireAdmin();
        return Result.success(orderService.getAdminOrderDetail(orderNo));
    }

    @Operation(summary = "预览可清理的过期订单")
    @GetMapping("/expired/preview")
    public Result<Map<String, Object>> previewExpiredOrders() {
        SecurityUtils.requireAdmin();
        SecurityUtils.requireGlobalAdmin();
        return Result.success(orderService.previewExpiredOrders());
    }

    @Operation(summary = "清理过期订单（释放残余锁座并退回优惠券）")
    @DeleteMapping("/expired")
    public Result<Map<String, Object>> cleanupExpiredOrders() {
        SecurityUtils.requireAdmin();
        SecurityUtils.requireGlobalAdmin();
        return Result.success(orderService.cleanupExpiredOrders());
    }

    @Operation(summary = "批量删除选定订单（逐条评估删除保护，保留支付/出票/退款记录）")
    @DeleteMapping
    public Result<Map<String, Object>> deleteOrders(@Valid @RequestBody OrderBatchDeleteDTO dto) {
        SecurityUtils.requireAdmin();
        return Result.success(orderService.deleteOrdersByAdmin(dto.getOrderIds()));
    }
}
