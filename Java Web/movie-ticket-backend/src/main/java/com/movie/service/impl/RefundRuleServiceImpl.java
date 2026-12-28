package com.movie.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.movie.dto.RefundRuleDTO;
import com.movie.entity.Cinema;
import com.movie.entity.Movie;
import com.movie.entity.Orders;
import com.movie.entity.RefundRule;
import com.movie.entity.Schedule;
import com.movie.enums.ResultCode;
import com.movie.exception.BusinessException;
import com.movie.mapper.CinemaMapper;
import com.movie.mapper.MovieMapper;
import com.movie.mapper.OrdersMapper;
import com.movie.mapper.RefundRuleMapper;
import com.movie.mapper.ScheduleMapper;
import com.movie.service.RefundRuleService;
import com.movie.vo.RefundRuleMatchVO;
import com.movie.vo.RefundRuleVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 退票规则配置与手续费计算实现
 *
 * 匹配顺序：范围更具体优先（场次 > 电影 > 影院 > 全局），同范围按 priority DESC、id DESC；
 * 命中规则按「距开场小时数区间 (min, max]」筛选；无命中时回退旧口径（不收手续费）。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RefundRuleServiceImpl implements RefundRuleService {

    private static final Map<Integer, String> SCOPE_NAMES = Map.of(
            1, "全局", 2, "影院", 3, "电影", 4, "场次"
    );

    private final RefundRuleMapper refundRuleMapper;
    private final CinemaMapper cinemaMapper;
    private final MovieMapper movieMapper;
    private final ScheduleMapper scheduleMapper;
    private final OrdersMapper ordersMapper;

    @Override
    public List<RefundRuleVO> listRules(Integer scopeType, Integer status) {
        List<RefundRuleVO> rules = refundRuleMapper.selectOrderedRules(scopeType, status);
        rules.forEach(this::decorate);
        return rules;
    }

    @Override
    public RefundRuleVO getRule(Long id) {
        RefundRuleVO vo = refundRuleMapper.selectRuleVOById(id);
        if (vo == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "退票规则不存在");
        }
        decorate(vo);
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RefundRuleVO createRule(RefundRuleDTO dto) {
        RefundRule rule = new RefundRule();
        copyToEntity(dto, rule);
        rule.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        validate(rule);
        refundRuleMapper.insert(rule);
        return getRule(rule.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RefundRuleVO updateRule(Long id, RefundRuleDTO dto) {
        RefundRule rule = refundRuleMapper.selectById(id);
        if (rule == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "退票规则不存在");
        }
        copyToEntity(dto, rule);
        if (dto.getStatus() != null) {
            rule.setStatus(dto.getStatus());
        }
        validate(rule);
        refundRuleMapper.updateById(rule);
        return getRule(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long id, Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "状态须为 0（禁用）或 1（启用）");
        }
        RefundRule rule = refundRuleMapper.selectById(id);
        if (rule == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "退票规则不存在");
        }
        RefundRule update = new RefundRule();
        update.setId(id);
        update.setStatus(status);
        refundRuleMapper.updateById(update);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteRule(Long id) {
        RefundRule rule = refundRuleMapper.selectById(id);
        if (rule == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "退票规则不存在");
        }
        refundRuleMapper.deleteById(id);
    }

    @Override
    public RefundRuleMatchVO match(Orders order, Schedule schedule, BigDecimal baseAmount, LocalDateTime now) {
        RefundRuleMatchVO result = new RefundRuleMatchVO();
        BigDecimal base = baseAmount == null ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                : baseAmount.setScale(2, RoundingMode.HALF_UP);
        result.setBaseAmount(base);
        result.setFee(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        result.setRefundAmount(base);
        result.setReason("无匹配的启用退票规则，按默认口径不收手续费");

        if (schedule == null || schedule.getStartTime() == null) {
            result.setReason("场次时间缺失，无法匹配退票规则");
            return result;
        }

        long minutes = Duration.between(now == null ? LocalDateTime.now() : now, schedule.getStartTime()).toMinutes();
        BigDecimal hours = BigDecimal.valueOf(minutes).divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
        result.setHoursBeforeStart(hours);

        List<RefundRuleVO> activeRules = refundRuleMapper.selectOrderedRules(null, 1);
        for (RefundRuleVO rule : activeRules) {
            if (!scopeMatches(rule, schedule)) {
                continue;
            }
            int min = rule.getHoursBeforeStartMin() == null ? 0 : rule.getHoursBeforeStartMin();
            int max = rule.getHoursBeforeStartMax() == null ? 99999 : rule.getHoursBeforeStartMax();
            BigDecimal hoursValue = BigDecimal.valueOf(minutes)
                    .divide(BigDecimal.valueOf(60), 4, RoundingMode.HALF_UP);
            if (hoursValue.compareTo(BigDecimal.valueOf(min)) <= 0
                    || hoursValue.compareTo(BigDecimal.valueOf(max)) > 0) {
                continue;
            }

            result.setMatched(true);
            result.setRuleId(rule.getId());
            result.setRuleName(rule.getRuleName());
            result.setScopeType(rule.getScopeType());
            result.setScopeName(SCOPE_NAMES.getOrDefault(rule.getScopeType(), "未知"));
            result.setRefundable(rule.getRefundable());
            result.setChangeable(rule.getChangeable());
            result.setChangeHoursBefore(rule.getChangeHoursBefore());
            result.setCouponReturn(rule.getCouponReturn());
            result.setReason(null);

            BigDecimal fee = calculateFee(rule, base);
            result.setFee(fee);
            result.setRefundAmount(base.subtract(fee).setScale(2, RoundingMode.HALF_UP));
            if (Integer.valueOf(0).equals(rule.getRefundable())) {
                result.setReason("命中规则「" + rule.getRuleName() + "」，该时段不允许退票");
            } else {
                result.setReason("命中规则「" + rule.getRuleName() + "」"
                        + (fee.compareTo(BigDecimal.ZERO) > 0 ? "，手续费 ¥" + fee : "，免手续费"));
            }
            log.debug("退票规则命中: orderNo={}, ruleId={}, hours={}, fee={}, refund={}",
                    order == null ? "-" : order.getOrderNo(), rule.getId(), hours, fee, result.getRefundAmount());
            return result;
        }
        return result;
    }

    @Override
    public RefundRuleMatchVO preview(String orderNo, Long scheduleId, BigDecimal ticketPrice, LocalDateTime startTime) {
        Orders order = null;
        Schedule schedule = null;
        BigDecimal base = ticketPrice;

        if (orderNo != null && !orderNo.isBlank()) {
            order = ordersMapper.selectOne(Wrappers.<Orders>lambdaQuery()
                    .eq(Orders::getOrderNo, orderNo.trim())
                    .last("LIMIT 1"));
            if (order == null) {
                throw new BusinessException(ResultCode.NOT_FOUND, "订单不存在");
            }
            schedule = scheduleMapper.selectById(order.getScheduleId());
            BigDecimal pay = order.getPayAmount() == null ? BigDecimal.ZERO : order.getPayAmount();
            BigDecimal refunded = order.getRefundAmount() == null ? BigDecimal.ZERO : order.getRefundAmount();
            base = pay.subtract(refunded).max(BigDecimal.ZERO);
        } else if (scheduleId != null) {
            schedule = scheduleMapper.selectById(scheduleId);
            if (schedule == null) {
                throw new BusinessException(ResultCode.NOT_FOUND, "场次不存在");
            }
            if (startTime != null) {
                Schedule copy = new Schedule();
                copy.setId(schedule.getId());
                copy.setCinemaId(schedule.getCinemaId());
                copy.setMovieId(schedule.getMovieId());
                copy.setStartTime(startTime);
                schedule = copy;
            }
            if (base == null) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "请提供票价或订单号");
            }
            if (base.compareTo(BigDecimal.ZERO) < 0) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "票价不能为负数");
            }
        } else {
            throw new BusinessException(ResultCode.BAD_REQUEST, "请提供订单号或场次ID与票价");
        }

        return match(order, schedule, base, LocalDateTime.now());
    }

    private boolean scopeMatches(RefundRuleVO rule, Schedule schedule) {
        return switch (rule.getScopeType() == null ? -1 : rule.getScopeType()) {
            case 1 -> true;
            case 2 -> schedule.getCinemaId() != null && schedule.getCinemaId().equals(rule.getScopeId());
            case 3 -> schedule.getMovieId() != null && schedule.getMovieId().equals(rule.getScopeId());
            case 4 -> schedule.getId() != null && schedule.getId().equals(rule.getScopeId());
            default -> false;
        };
    }

    private BigDecimal calculateFee(RefundRuleVO rule, BigDecimal base) {
        BigDecimal fee;
        if (Integer.valueOf(1).equals(rule.getFeeType())) {
            fee = rule.getFeeValue() == null ? BigDecimal.ZERO : rule.getFeeValue();
        } else {
            BigDecimal rate = rule.getFeeRate() == null ? BigDecimal.ZERO : rule.getFeeRate();
            fee = base.multiply(rate).setScale(2, RoundingMode.HALF_UP);
        }
        if (rule.getMinFee() != null && rule.getMinFee().compareTo(BigDecimal.ZERO) > 0
                && fee.compareTo(rule.getMinFee()) < 0) {
            fee = rule.getMinFee();
        }
        if (rule.getMaxFee() != null && rule.getMaxFee().compareTo(BigDecimal.ZERO) > 0
                && fee.compareTo(rule.getMaxFee()) > 0) {
            fee = rule.getMaxFee();
        }
        return fee.max(BigDecimal.ZERO).min(base).setScale(2, RoundingMode.HALF_UP);
    }

    private void copyToEntity(RefundRuleDTO dto, RefundRule rule) {
        rule.setRuleName(dto.getRuleName().trim());
        rule.setScopeType(dto.getScopeType());
        rule.setScopeId(dto.getScopeId());
        rule.setHoursBeforeStartMin(dto.getHoursBeforeStartMin());
        rule.setHoursBeforeStartMax(dto.getHoursBeforeStartMax());
        rule.setFeeType(dto.getFeeType());
        rule.setFeeValue(dto.getFeeValue());
        rule.setFeeRate(dto.getFeeRate());
        rule.setMinFee(dto.getMinFee());
        rule.setMaxFee(dto.getMaxFee());
        rule.setRefundable(dto.getRefundable());
        rule.setChangeable(dto.getChangeable());
        rule.setChangeHoursBefore(dto.getChangeHoursBefore() == null ? 2 : dto.getChangeHoursBefore());
        rule.setCouponReturn(dto.getCouponReturn() == null ? 1 : dto.getCouponReturn());
        rule.setPriority(dto.getPriority() == null ? 0 : dto.getPriority());
        if (dto.getStatus() != null) {
            rule.setStatus(dto.getStatus());
        }
    }

    private void validate(RefundRule rule) {
        if (rule.getScopeType() == 1) {
            if (rule.getScopeId() == null || rule.getScopeId() != 0L) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "全局规则的 scopeId 必须为 0");
            }
        } else if (rule.getScopeId() == null || rule.getScopeId() <= 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "范围对象ID必须大于 0");
        } else if (rule.getScopeType() == 2 && cinemaMapper.selectById(rule.getScopeId()) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "指定的影院不存在");
        } else if (rule.getScopeType() == 3 && movieMapper.selectById(rule.getScopeId()) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "指定的电影不存在");
        } else if (rule.getScopeType() == 4 && scheduleMapper.selectById(rule.getScopeId()) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "指定的场次不存在");
        }
        if (rule.getHoursBeforeStartMax() <= rule.getHoursBeforeStartMin()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "距开场小时上限必须大于下限");
        }
        if (Integer.valueOf(1).equals(rule.getFeeType())) {
            if (rule.getFeeValue() == null) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "固定金额手续费请填写 feeValue");
            }
        } else if (rule.getFeeRate() == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "按比例手续费请填写 feeRate");
        }
        BigDecimal minFee = rule.getMinFee() == null ? BigDecimal.ZERO : rule.getMinFee();
        if (rule.getMaxFee() != null && rule.getMaxFee().compareTo(BigDecimal.ZERO) > 0
                && rule.getMaxFee().compareTo(minFee) < 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "最高手续费不能低于最低手续费");
        }
    }

    private void decorate(RefundRuleVO vo) {
        if (vo.getScopeType() != null) {
            String scope = SCOPE_NAMES.getOrDefault(vo.getScopeType(), "未知");
            if (vo.getScopeType() != 1) {
                scope = vo.getScopeName() != null ? vo.getScopeName() : scope + " #" + vo.getScopeId();
            }
            vo.setScopeName(scope);
        }
        vo.setHoursText("(" + vo.getHoursBeforeStartMin() + ", " + vo.getHoursBeforeStartMax() + "] 小时");
        if (Integer.valueOf(1).equals(vo.getFeeType())) {
            vo.setFeeText("固定 ¥" + (vo.getFeeValue() == null ? "0.00" : vo.getFeeValue().toPlainString()));
        } else {
            BigDecimal pct = vo.getFeeRate() == null ? BigDecimal.ZERO : vo.getFeeRate().multiply(BigDecimal.valueOf(100));
            vo.setFeeText(pct.stripTrailingZeros().toPlainString() + "%"
                    + (vo.getMinFee() != null && vo.getMinFee().compareTo(BigDecimal.ZERO) > 0
                    ? "（最低 ¥" + vo.getMinFee().toPlainString() + "）" : "")
                    + (vo.getMaxFee() != null && vo.getMaxFee().compareTo(BigDecimal.ZERO) > 0
                    ? "（封顶 ¥" + vo.getMaxFee().toPlainString() + "）" : ""));
        }
    }
}
