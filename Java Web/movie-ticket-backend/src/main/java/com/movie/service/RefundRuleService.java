package com.movie.service;

import com.movie.dto.RefundRuleDTO;
import com.movie.entity.Orders;
import com.movie.entity.Schedule;
import com.movie.vo.RefundRuleMatchVO;
import com.movie.vo.RefundRuleVO;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 退票规则管理与手续费试算服务
 */
public interface RefundRuleService {

    List<RefundRuleVO> listRules(Integer scopeType, Integer status);

    RefundRuleVO getRule(Long id);

    RefundRuleVO createRule(RefundRuleDTO dto);

    RefundRuleVO updateRule(Long id, RefundRuleDTO dto);

    void updateStatus(Long id, Integer status);

    void deleteRule(Long id);

    /**
     * 按范围具体度（场次 > 电影 > 影院 > 全局）与优先级匹配退票规则并计算手续费
     *
     * @param order      订单（可为空，试算时按场次与票价独立传入）
     * @param schedule   场次
     * @param baseAmount 可退基数
     * @param now        当前时间
     */
    RefundRuleMatchVO match(Orders order, Schedule schedule, BigDecimal baseAmount, LocalDateTime now);

    /** 按订单号或场次+票价进行退票费用试算 */
    RefundRuleMatchVO preview(String orderNo, Long scheduleId, BigDecimal ticketPrice, LocalDateTime startTime);
}
