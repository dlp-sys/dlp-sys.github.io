package com.movie.controller;

import com.movie.common.PageResult;
import com.movie.common.Result;
import com.movie.dto.TicketVerifyDTO;
import com.movie.service.TicketService;
import com.movie.utils.SecurityUtils;
import com.movie.vo.TicketVO;
import com.movie.vo.TicketVerifyVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.Map;

/**
 * 管理员电子票核验与自动过期接口
 */
@Tag(name = "管理员-电子票核验")
@RestController
@RequestMapping("/api/admin/tickets")
@RequiredArgsConstructor
public class AdminTicketController {

    private final TicketService ticketService;

    @Operation(summary = "电子票状态统计（统计前自动过期超时未核验票）")
    @GetMapping("/stats")
    public Result<Map<String, Object>> getStats() {
        return Result.success(ticketService.getStats());
    }

    @Operation(summary = "分页查询电子票列表（verifiableOnly=true 仅返回可核验票）")
    @GetMapping
    public Result<PageResult<TicketVO>> pageTickets(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Long scheduleId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false, defaultValue = "false") Boolean verifiableOnly,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        return Result.success(ticketService.pageAdminTickets(keyword, status, scheduleId, date,
                verifiableOnly, pageNum, pageSize));
    }

    @Operation(summary = "查询单张电子票详情与核验状态")
    @GetMapping("/{id}")
    public Result<TicketVO> getTicket(@PathVariable Long id) {
        return Result.success(ticketService.getAdminTicket(id));
    }

    @Operation(summary = "核销码/二维码核验电子票")
    @PostMapping("/verify")
    public Result<TicketVerifyVO> verifyByCode(@Valid @RequestBody TicketVerifyDTO dto) {
        return Result.success(ticketService.verify(dto.getCode()));
    }

    @Operation(summary = "按票 ID 核验电子票")
    @PatchMapping("/{id}/verify")
    public Result<TicketVerifyVO> verifyById(@PathVariable Long id) {
        return Result.success(ticketService.verifyById(id));
    }

    @Operation(summary = "手动扫描并自动过期超时未核验电子票")
    @PostMapping("/expire")
    public Result<Map<String, Object>> expireOverdue() {
        SecurityUtils.requireAdmin();
        SecurityUtils.requireGlobalAdmin();
        int expired = ticketService.expireOverdueTickets();
        return Result.success(Map.of("expired", expired));
    }
}
