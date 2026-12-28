package com.movie.controller;

import com.movie.dto.RefundRuleDTO;
import com.movie.dto.RefundRulePreviewDTO;
import com.movie.service.RefundRuleService;
import com.movie.utils.SecurityUtils;
import com.movie.vo.RefundRuleMatchVO;
import com.movie.vo.RefundRuleVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.movie.common.Result;

import java.util.List;
import java.util.Map;

/**
 * 管理员退票规则配置与手续费试算接口
 */
@Tag(name = "管理员-退票规则")
@RestController
@RequestMapping("/api/admin/refund-rules")
@RequiredArgsConstructor
public class AdminRefundRuleController {

    private final RefundRuleService refundRuleService;

    @Operation(summary = "查询退票规则列表")
    @GetMapping
    public Result<List<RefundRuleVO>> listRules(
            @RequestParam(required = false) Integer scopeType,
            @RequestParam(required = false) Integer status) {
        SecurityUtils.requireAdmin();
        return Result.success(refundRuleService.listRules(scopeType, status));
    }

    @Operation(summary = "查询退票规则详情")
    @GetMapping("/{id}")
    public Result<RefundRuleVO> getRule(@PathVariable Long id) {
        SecurityUtils.requireAdmin();
        return Result.success(refundRuleService.getRule(id));
    }

    @Operation(summary = "新增退票规则")
    @PostMapping
    public Result<RefundRuleVO> createRule(@Valid @RequestBody RefundRuleDTO dto) {
        SecurityUtils.requireAdmin();
        return Result.success(refundRuleService.createRule(dto));
    }

    @Operation(summary = "编辑退票规则")
    @PutMapping("/{id}")
    public Result<RefundRuleVO> updateRule(@PathVariable Long id, @Valid @RequestBody RefundRuleDTO dto) {
        SecurityUtils.requireAdmin();
        return Result.success(refundRuleService.updateRule(id, dto));
    }

    @Operation(summary = "启用/禁用退票规则")
    @PatchMapping("/{id}/status")
    public Result<Object> updateStatus(@PathVariable Long id, @RequestBody Map<String, Integer> body) {
        SecurityUtils.requireAdmin();
        refundRuleService.updateStatus(id, body.get("status"));
        return Result.success();
    }

    @Operation(summary = "删除退票规则（逻辑删除）")
    @DeleteMapping("/{id}")
    public Result<Object> deleteRule(@PathVariable Long id) {
        SecurityUtils.requireAdmin();
        refundRuleService.deleteRule(id);
        return Result.success();
    }

    @Operation(summary = "按订单号或场次+票价试算退票手续费")
    @PostMapping("/preview")
    public Result<RefundRuleMatchVO> preview(@Valid @RequestBody RefundRulePreviewDTO dto) {
        SecurityUtils.requireAdmin();
        return Result.success(refundRuleService.preview(
                dto.getOrderNo(), dto.getScheduleId(), dto.getTicketPrice(), dto.getStartTime()));
    }
}
