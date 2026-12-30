package com.movie.service.impl;

import com.movie.common.PageResult;
import com.movie.enums.ResultCode;
import com.movie.exception.BusinessException;
import com.movie.mapper.TicketMapper;
import com.movie.service.SystemConfigService;
import com.movie.service.TicketService;
import com.movie.utils.SecurityUtils;
import com.movie.vo.TicketVO;
import com.movie.vo.TicketVerifyVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 电子票核验服务实现
 *
 * 核验有效期按「场次结束时间 + ticket.verify.grace.minutes 宽限分钟」判定；
 * 同时结合当前系统日期时间，超时仍未检票的有效票(1)自动置为已过期(4)，
 * 已检票(2)、已退票(3)不受影响，财务与订单数据保持不变。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TicketServiceImpl implements TicketService {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final String CONFIG_GRACE_MINUTES = "ticket.verify.grace.minutes";

    private final TicketMapper ticketMapper;
    private final SystemConfigService systemConfigService;

    @Override
    public PageResult<TicketVO> pageAdminTickets(String keyword, Integer status, Long scheduleId,
                                                 LocalDate date, Boolean verifiableOnly,
                                                 Integer pageNum, Integer pageSize) {
        SecurityUtils.requireAdmin();
        expireOverdueTickets();
        int pn = Math.max(1, pageNum == null ? 1 : pageNum);
        int ps = Math.min(100, Math.max(1, pageSize == null ? 10 : pageSize));
        LocalDateTime now = LocalDateTime.now();
        int grace = graceMinutes();
        boolean onlyVerifiable = Boolean.TRUE.equals(verifiableOnly);
        // 影院管理员仅可查询本影院场次的电子票；全域管理员 cinemaId 为 null，条件不生效
        Long cinemaScope = SecurityUtils.getCinemaId();
        List<TicketVO> records = ticketMapper.pageTickets(keyword, status, scheduleId, date,
                onlyVerifiable, now, grace, (pn - 1) * ps, ps, cinemaScope);
        records.forEach(this::applyVerifyFlags);
        long total = ticketMapper.countTickets(keyword, status, scheduleId, date,
                onlyVerifiable, now, grace, cinemaScope);
        return PageResult.of(records, total, pn, ps);
    }

    @Override
    public TicketVO getAdminTicket(Long id) {
        SecurityUtils.requireAdmin();
        expireOverdueTickets();
        TicketVO vo = ticketMapper.selectTicketVOById(id, LocalDateTime.now(), graceMinutes());
        if (vo == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "电子票不存在");
        }
        applyVerifyFlags(vo);
        return vo;
    }

    @Override
    public Map<String, Object> getStats() {
        SecurityUtils.requireAdmin();
        expireOverdueTickets();
        Map<Integer, Integer> counts = new LinkedHashMap<>();
        for (Map<String, Object> row : ticketMapper.countByStatus(SecurityUtils.getCinemaId())) {
            Object s = row.get("status");
            Object t = row.get("total");
            if (s != null && t != null) {
                counts.put(((Number) s).intValue(), ((Number) t).intValue());
            }
        }
        int total = counts.values().stream().mapToInt(Integer::intValue).sum();
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("total", total);
        stats.put("pendingIssue", counts.getOrDefault(0, 0));
        stats.put("valid", counts.getOrDefault(1, 0));
        stats.put("checked", counts.getOrDefault(2, 0));
        stats.put("refunded", counts.getOrDefault(3, 0));
        stats.put("expired", counts.getOrDefault(4, 0));
        stats.put("graceMinutes", graceMinutes());
        stats.put("serverTime", LocalDateTime.now());
        stats.put("today", LocalDate.now());
        return stats;
    }

    @Override
    public TicketVerifyVO verify(String code) {
        SecurityUtils.requireAdmin();
        if (code == null || code.trim().isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "请输入核销码或扫码内容");
        }
        expireOverdueTickets();
        String input = code.trim();
        TicketVO ticket = findByCode(input);
        if (ticket == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "未找到该电子票，请核对核销码或二维码内容");
        }
        return doVerify(ticket);
    }

    @Override
    public TicketVerifyVO verifyById(Long id) {
        SecurityUtils.requireAdmin();
        expireOverdueTickets();
        TicketVO ticket = ticketMapper.selectTicketVOById(id, LocalDateTime.now(), graceMinutes());
        if (ticket == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "电子票不存在");
        }
        return doVerify(ticket);
    }

    @Override
    public int expireOverdueTickets() {
        int count = ticketMapper.expireOverdueTickets(LocalDateTime.now(), graceMinutes());
        if (count > 0) {
            log.info("超时未核验电子票自动过期: {} 张", count);
        }
        return count;
    }

    private int graceMinutes() {
        return Math.max(0, systemConfigService.getInt(CONFIG_GRACE_MINUTES, 0));
    }

    /**
     * 管理员影院维度校验：影院管理员只能核销本影院场次的电子票
     * verify(code) 与 verifyById(id) 均经由 doVerify 走此校验
     */
    private void checkCinemaScope(TicketVO ticket) {
        Long cinemaScope = SecurityUtils.getCinemaId();
        if (cinemaScope != null && !cinemaScope.equals(ticket.getCinemaId())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "该电子票不属于当前影院");
        }
    }

    private TicketVO findByCode(String input) {
        LocalDateTime now = LocalDateTime.now();
        int grace = graceMinutes();
        TicketVO ticket = ticketMapper.selectTicketVOByCode(input, now, grace);
        if (ticket != null) {
            return ticket;
        }
        // 兼容二维码内容 "MOVIETICKET|票号|座位" 或带参数的扫码链接
        String candidate = extractTicketNo(input);
        if (candidate != null && !candidate.equals(input)) {
            return ticketMapper.selectTicketVOByCode(candidate, now, grace);
        }
        return null;
    }

    private String extractTicketNo(String input) {
        if (input.contains("|")) {
            String[] parts = input.split("\\|");
            if (parts.length >= 2) {
                return parts[1].trim();
            }
        }
        for (String key : new String[]{"ticketNo=", "ticket_no=", "code="}) {
            int idx = input.indexOf(key);
            if (idx >= 0) {
                String value = input.substring(idx + key.length());
                int amp = value.indexOf('&');
                return (amp > 0 ? value.substring(0, amp) : value).trim();
            }
        }
        return null;
    }

    private TicketVerifyVO doVerify(TicketVO ticket) {
        LocalDateTime now = LocalDateTime.now();
        checkCinemaScope(ticket);
        Integer status = ticket.getTicketStatus();
        if (status == null || status == 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "电子票尚未出票，无法核验");
        }
        if (Integer.valueOf(2).equals(status)) {
            String at = ticket.getCheckTime() == null ? "" : ticket.getCheckTime().format(TIME_FMT) + " ";
            throw new BusinessException(ResultCode.CONFLICT, "该电子票已于 " + at + "检票，请勿重复核验");
        }
        if (Integer.valueOf(3).equals(status)) {
            throw new BusinessException(ResultCode.CONFLICT, "该电子票已退票，无法核验");
        }
        if (Integer.valueOf(4).equals(status)) {
            throw new BusinessException(ResultCode.CONFLICT, "该电子票已超时未核验，已自动过期");
        }
        // 当前日期时间已超过核验截止时间：立即自动过期并拒绝核验
        boolean overdue = Boolean.TRUE.equals(ticket.getOverdue())
                || (ticket.getVerifyDeadline() != null && now.isAfter(ticket.getVerifyDeadline()));
        if (overdue) {
            ticketMapper.expireTicketById(ticket.getId(), now);
            String deadline = ticket.getVerifyDeadline() == null ? "" : "，截止 " + ticket.getVerifyDeadline().format(TIME_FMT);
            throw new BusinessException(ResultCode.CONFLICT, "该电子票已超过核验有效期" + deadline + "，已自动过期");
        }

        int updated = ticketMapper.verifyTicket(ticket.getId(), now, SecurityUtils.getCinemaId());
        if (updated != 1) {
            throw new BusinessException(ResultCode.CONFLICT, "电子票状态已变更，请刷新后重新核验");
        }
        log.info("电子票核验成功: ticketNo={}, seat={}, checkTime={}",
                ticket.getTicketNo(), ticket.getSeatCode(), now);

        TicketVerifyVO vo = new TicketVerifyVO();
        vo.setTicketId(ticket.getId());
        vo.setTicketNo(ticket.getTicketNo());
        vo.setOrderNo(ticket.getOrderNo());
        vo.setMovieName(ticket.getMovieName());
        vo.setCinemaName(ticket.getCinemaName());
        vo.setHallName(ticket.getHallName());
        vo.setStartTime(ticket.getStartTime());
        vo.setEndTime(ticket.getEndTime());
        vo.setSeatCode(ticket.getSeatCode());
        vo.setUsername(ticket.getUsername());
        vo.setCheckTime(now);
        vo.setVerifiedAt(now);
        vo.setVerifyDeadline(ticket.getVerifyDeadline());
        return vo;
    }

    private void applyVerifyFlags(TicketVO vo) {
        Integer status = vo.getTicketStatus();
        LocalDateTime now = LocalDateTime.now();
        boolean overdue = Boolean.TRUE.equals(vo.getOverdue())
                || (vo.getVerifyDeadline() != null && now.isAfter(vo.getVerifyDeadline()));
        vo.setOverdue(overdue);
        boolean verifiable = Integer.valueOf(1).equals(status) && !overdue;
        vo.setVerifiable(verifiable);
        if (verifiable) {
            vo.setVerifyLockReason(null);
        } else if (Integer.valueOf(2).equals(status)) {
            vo.setVerifyLockReason("已于 " + (vo.getCheckTime() == null ? "" : vo.getCheckTime().format(TIME_FMT)) + " 检票");
        } else if (Integer.valueOf(3).equals(status)) {
            vo.setVerifyLockReason("已退票");
        } else if (Integer.valueOf(4).equals(status) || overdue) {
            vo.setVerifyLockReason("超时未核验，已自动过期");
        } else {
            vo.setVerifyLockReason("待出票");
        }
    }
}
