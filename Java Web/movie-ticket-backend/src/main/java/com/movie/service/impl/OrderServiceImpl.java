package com.movie.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.movie.common.PageResult;
import com.movie.dto.CreateOrderDTO;
import com.movie.entity.Cinema;
import com.movie.entity.Coupon;
import com.movie.entity.Hall;
import com.movie.entity.Movie;
import com.movie.entity.OrderItem;
import com.movie.entity.Orders;
import com.movie.entity.PaymentRecord;
import com.movie.entity.RefundRecord;
import com.movie.entity.Schedule;
import com.movie.entity.ScheduleSeat;
import com.movie.entity.Ticket;
import com.movie.enums.OrderStatusEnum;
import com.movie.enums.ResultCode;
import com.movie.enums.SeatStatusEnum;
import com.movie.exception.BusinessException;
import com.movie.mapper.CinemaMapper;
import com.movie.mapper.CouponMapper;
import com.movie.mapper.HallMapper;
import com.movie.mapper.MovieMapper;
import com.movie.mapper.OrderItemMapper;
import com.movie.mapper.OrdersMapper;
import com.movie.mapper.PaymentRecordMapper;
import com.movie.mapper.RefundRecordMapper;
import com.movie.mapper.ScheduleMapper;
import com.movie.mapper.ScheduleSeatMapper;
import com.movie.mapper.TicketMapper;
import com.movie.query.PageQuery;
import com.movie.service.CouponService;
import com.movie.service.OrderService;
import com.movie.service.ShowtimeService;
import com.movie.service.SysMessageService;
import com.movie.service.TicketService;
import com.movie.service.SystemConfigService;
import com.movie.utils.BusinessNoGenerator;
import com.movie.utils.SecurityUtils;
import com.movie.vo.OrderVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 订单服务实现：创建订单、锁定座位、生成订单明细在同一事务中完成
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrdersMapper ordersMapper;
    private final OrderItemMapper orderItemMapper;
    private final ScheduleSeatMapper scheduleSeatMapper;
    private final ScheduleMapper scheduleMapper;
    private final MovieMapper movieMapper;
    private final CinemaMapper cinemaMapper;
    private final HallMapper hallMapper;
    private final TicketMapper ticketMapper;
    private final PaymentRecordMapper paymentRecordMapper;
    private final RefundRecordMapper refundRecordMapper;
    private final ShowtimeService showtimeService;
    private final SystemConfigService systemConfigService;
    private final SysMessageService sysMessageService;
    private final TicketService ticketService;
    private final CouponService couponService;
    private final CouponMapper couponMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderVO createOrder(Long userId, CreateOrderDTO dto) {
        Long scheduleId = dto.getScheduleId();
        Schedule schedule = showtimeService.getSellableSchedule(scheduleId);
        showtimeService.releaseExpiredLocks(scheduleId);

        List<Long> seatIds = new LinkedHashSet<>(dto.getSeatIds()).stream().toList();
        int maxTickets = systemConfigService.getInt("order.max.seats", systemConfigService.getInt("order.max.tickets", 6));
        if (seatIds.isEmpty() || seatIds.size() > maxTickets) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "购票数量须为 1-" + maxTickets + " 张");
        }
        Long duplicated = orderItemMapper.countDuplicateSeats(userId, scheduleId, seatIds);
        if (duplicated != null && duplicated > 0) {
            throw new BusinessException(ResultCode.CONFLICT, "同一用户、同一场次不能重复提交相同座位");
        }

        Map<Long, ScheduleSeat> seatMap = scheduleSeatMapper.selectList(
                        Wrappers.<ScheduleSeat>lambdaQuery()
                                .eq(ScheduleSeat::getScheduleId, scheduleId)
                                .in(ScheduleSeat::getSeatId, seatIds))
                .stream().collect(Collectors.toMap(ScheduleSeat::getSeatId, Function.identity()));
        if (seatMap.size() != seatIds.size()) {
            throw new BusinessException(ResultCode.NOT_FOUND, "部分座位不属于当前场次");
        }

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime expireTime = now.plusMinutes(systemConfigService.getInt("order.expire.minutes", 10));
        BigDecimal totalAmount = schedule.getPrice().multiply(BigDecimal.valueOf(seatIds.size()));
        String orderNo = BusinessNoGenerator.generate("MT");

        // 可选优惠券：同一事务内校验 + CAS 核销，失败抛异常回滚整单；不传 userCouponId 时金额口径与原先完全一致
        BigDecimal discountAmount = BigDecimal.ZERO;
        BigDecimal payAmount = totalAmount;
        Long couponId = null;
        if (dto.getUserCouponId() != null) {
            CouponService.AppliedCoupon applied = couponService.applyForOrder(
                    userId, dto.getUserCouponId(), schedule, seatIds.size(), totalAmount, orderNo, now);
            discountAmount = applied.discountAmount();
            payAmount = applied.payAmount();
            couponId = applied.couponId();
        }

        // 1. 创建订单主表（先取订单 ID 供座位占用使用）
        Orders order = new Orders();
        order.setOrderNo(orderNo);
        order.setUserId(userId);
        order.setScheduleId(scheduleId);
        order.setTotalAmount(totalAmount);
        order.setOriginalAmount(totalAmount);
        order.setCouponId(couponId);
        order.setUserCouponId(dto.getUserCouponId());
        order.setDiscountAmount(discountAmount);
        order.setPayAmount(payAmount);
        order.setRefundAmount(BigDecimal.ZERO);
        order.setOrderStatus(OrderStatusEnum.PENDING_PAY.getCode());
        order.setPayStatus(0);
        order.setExpireTime(expireTime);
        order.setRemark(dto.getRemark());
        ordersMapper.insert(order);

        // 2. 乐观锁 CAS 锁定座位（与订单、明细同事务）
        for (Long seatId : seatIds) {
            ScheduleSeat row = seatMap.get(seatId);
            int fromStatus = row.getStatus();
            if (fromStatus == SeatStatusEnum.AVAILABLE.getCode()
                    || fromStatus == SeatStatusEnum.REFUNDED.getCode()) {
                // 可选 / 已退票座位 -> 锁定
            } else if (fromStatus == SeatStatusEnum.LOCKED.getCode()
                    && userId.equals(row.getLockUserId())
                    && row.getLockExpireTime() != null
                    && row.getLockExpireTime().isAfter(now)) {
                // 用户已通过临时锁座接口预锁，续期至订单支付截止时间
            } else {
                throw new BusinessException(ResultCode.SEAT_NOT_AVAILABLE,
                        "座位 " + row.getSeatCode() + " 已被占用，请重新选座");
            }
            int affected = scheduleSeatMapper.casUpdate(
                    scheduleId, seatId, fromStatus, SeatStatusEnum.LOCKED.getCode(),
                    userId, expireTime, order.getId(), row.getVersion());
            if (affected != 1) {
                throw new BusinessException(ResultCode.SEAT_NOT_AVAILABLE,
                        "座位 " + row.getSeatCode() + " 并发冲突，请重新选座");
            }
        }

        // 3. 生成订单明细
        for (Long seatId : seatIds) {
            OrderItem item = new OrderItem();
            item.setOrderId(order.getId());
            item.setScheduleId(scheduleId);
            item.setSeatId(seatId);
            item.setSeatCode(seatMap.get(seatId).getSeatCode());
            item.setTicketPrice(schedule.getPrice());
            item.setStatus(1);
            orderItemMapper.insert(item);
        }

        sysMessageService.send(userId, "订单创建成功",
                "订单 " + order.getOrderNo() + " 已创建，请在 " + expireTime + " 前完成支付，超时座位将自动释放。",
                1, order.getOrderNo());
        return buildOrderVO(order);
    }

    @Override
    public PageResult<OrderVO> pageMyOrders(Long userId, PageQuery query, Integer orderStatus) {
        IPage<Orders> page = ordersMapper.selectPage(
                new Page<>(query.getPageNum(), query.getPageSize()),
                Wrappers.<Orders>lambdaQuery()
                        .eq(Orders::getUserId, userId)
                        .eq(orderStatus != null, Orders::getOrderStatus, orderStatus)
                        .orderByDesc(Orders::getCreateTime));
        return toPageResult(page);
    }

    @Override
    public PageResult<OrderVO> pageAllOrders(PageQuery query, Integer orderStatus, Boolean expiredOnly) {
        // 影院管理员强制仅查询本影院订单；全域管理员 cinemaId 为 null，条件不生效
        Long cinemaScope = SecurityUtils.getCinemaId();
        if (!Boolean.TRUE.equals(expiredOnly)) {
            IPage<Orders> page = ordersMapper.selectPage(
                    new Page<>(query.getPageNum(), query.getPageSize()),
                    applyCinemaScope(Wrappers.<Orders>lambdaQuery()
                            .eq(orderStatus != null, Orders::getOrderStatus, orderStatus)
                            .orderByDesc(Orders::getCreateTime), cinemaScope));
            return toPageResult(page);
        }
        // 过期判定依赖场次放映时间，先按状态筛选后在内存中判定并手工分页
        List<Orders> all = ordersMapper.selectList(applyCinemaScope(Wrappers.<Orders>lambdaQuery()
                .eq(orderStatus != null, Orders::getOrderStatus, orderStatus)
                .orderByDesc(Orders::getCreateTime), cinemaScope));
        List<OrderVO> expired = all.stream()
                .map(this::buildOrderVO)
                .filter(vo -> Boolean.TRUE.equals(vo.getExpired()))
                .toList();
        int pn = Math.max(1, (int) query.getPageNum());
        int ps = Math.max(1, (int) query.getPageSize());
        int from = Math.min(expired.size(), (pn - 1) * ps);
        int to = Math.min(expired.size(), from + ps);
        return PageResult.of(expired.subList(from, to), expired.size(), pn, ps);
    }

    @Override
    public OrderVO getOrderDetail(Long userId, String orderNo, boolean admin) {
        Orders order = requireOrder(orderNo);
        if (!admin && !userId.equals(order.getUserId())) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        ticketService.expireOverdueTickets();
        return buildOrderVO(order);
    }

    @Override
    public OrderVO getAdminOrderDetail(String orderNo) {
        Orders order = requireOrder(orderNo);
        Long cinemaScope = SecurityUtils.getCinemaId();
        if (cinemaScope != null && !cinemaScope.equals(resolveOrderCinemaId(order))) {
            throw new BusinessException(ResultCode.FORBIDDEN, "该订单不属于当前影院");
        }
        ticketService.expireOverdueTickets();
        // 复用用户端订单详情的组装逻辑（明细/电子票/支付记录）
        return buildOrderVO(order);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelOrderByUser(Long userId, String orderNo) {
        Orders order = requireOrder(orderNo);
        if (!userId.equals(order.getUserId())) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        if (!Integer.valueOf(OrderStatusEnum.PENDING_PAY.getCode()).equals(order.getOrderStatus())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "当前订单状态不允许取消");
        }
        cancelOrderInternal(order);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteMyOrder(Long userId, String orderNo) {
        Orders order = requireOrder(orderNo);
        if (!userId.equals(order.getUserId())) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        int status = order.getOrderStatus() == null ? 0 : order.getOrderStatus();
        if (OrderStatusEnum.PAID.getCode() == status) {
            // 场次已结束且无审核中退票单时允许直接删除，避免「退不了票也改不了签 yet 不能删」的死锁
            if (!isScheduleEnded(order)) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "已支付订单请先申请退票，退票完成后再删除");
            }
            Long pendingRefund = refundRecordMapper.selectCount(Wrappers.<RefundRecord>lambdaQuery()
                    .eq(RefundRecord::getOrderNo, order.getOrderNo())
                    .eq(RefundRecord::getRefundStatus, 0));
            if (pendingRefund != null && pendingRefund > 0) {
                throw new BusinessException(ResultCode.CONFLICT, "该订单有审核中的退票申请，请等待审核完成后再删除");
            }
        }
        if (OrderStatusEnum.PENDING_PAY.getCode() == status && hasFinancialRecords(order)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "该订单已有支付或出票记录，请刷新订单状态后处理");
        }
        // 待支付订单先释放锁座并退回已核销优惠券
        if (OrderStatusEnum.PENDING_PAY.getCode() == status) {
            cancelOrderInternal(order, "订单已删除",
                    "订单 " + order.getOrderNo() + " 已删除，锁定座位与优惠券已释放。");
        }
        // 仅清理未支付占位二维码记录；已支付的支付、出票、退款记录保留用于对账
        paymentRecordMapper.delete(Wrappers.<PaymentRecord>lambdaQuery()
                .eq(PaymentRecord::getOrderNo, order.getOrderNo())
                .eq(PaymentRecord::getPayStatus, 0));
        orderItemMapper.delete(Wrappers.<OrderItem>lambdaQuery()
                .eq(OrderItem::getOrderId, order.getId()));
        ordersMapper.deleteById(order.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int cancelExpiredOrders() {
        List<Orders> expired = ordersMapper.selectList(Wrappers.<Orders>lambdaQuery()
                .eq(Orders::getOrderStatus, OrderStatusEnum.PENDING_PAY.getCode())
                .lt(Orders::getExpireTime, LocalDateTime.now()));
        for (Orders order : expired) {
            try {
                cancelOrderInternal(order);
            } catch (Exception e) {
                log.error("取消超时订单失败: orderNo={}", order.getOrderNo(), e);
            }
        }
        return expired.size();
    }

    @Override
    public Map<String, Object> previewExpiredOrders() {
        List<Orders> candidates = selectExpiredOrders();
        int deletable = 0;
        int archivable = 0;
        BigDecimal amount = BigDecimal.ZERO;
        for (Orders order : candidates) {
            if (Integer.valueOf(OrderStatusEnum.PAID.getCode()).equals(order.getOrderStatus())) {
                if (hasPendingRefund(order)) {
                    continue;
                }
                archivable++;
            } else if (!hasFinancialRecords(order)) {
                deletable++;
            } else {
                continue;
            }
            amount = amount.add(order.getPayAmount() == null ? BigDecimal.ZERO : order.getPayAmount());
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("count", candidates.size());
        result.put("deletable", deletable);
        result.put("archivable", archivable);
        result.put("skipped", candidates.size() - deletable - archivable);
        result.put("totalAmount", amount);
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> cleanupExpiredOrders() {
        List<Orders> candidates = selectExpiredOrders();
        int deleted = 0;
        int archived = 0;
        int skipped = 0;
        int releasedSeats = 0;
        for (Orders order : candidates) {
            if (Integer.valueOf(OrderStatusEnum.PAID.getCode()).equals(order.getOrderStatus())) {
                // 场次已结束的已支付订单归档为「已完成」，支付/电子票/退款记录完整保留用于对账
                if (hasPendingRefund(order)) {
                    skipped++;
                    continue;
                }
                order.setOrderStatus(OrderStatusEnum.FINISHED.getCode());
                order.setUpdateTime(LocalDateTime.now());
                ordersMapper.updateById(order);
                archived++;
                continue;
            }
            if (hasFinancialRecords(order)) {
                skipped++;
                continue;
            }
            long locks = nvl(scheduleSeatMapper.selectCount(Wrappers.<ScheduleSeat>lambdaQuery()
                    .eq(ScheduleSeat::getOrderId, order.getId())
                    .eq(ScheduleSeat::getStatus, SeatStatusEnum.LOCKED.getCode())));
            releasedSeats += (int) locks;
            if (Integer.valueOf(OrderStatusEnum.PENDING_PAY.getCode()).equals(order.getOrderStatus())) {
                cancelOrderInternal(order);
            }
            // 仅逻辑删除未支付的占位支付记录（二维码已超时失效）
            paymentRecordMapper.delete(Wrappers.<PaymentRecord>lambdaQuery()
                    .eq(PaymentRecord::getOrderNo, order.getOrderNo())
                    .eq(PaymentRecord::getPayStatus, 0));
            ordersMapper.deleteById(order.getId());
            deleted++;
        }
        if (archived > 0) {
            ticketService.expireOverdueTickets();
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("deletedCount", deleted);
        result.put("archivedCount", archived);
        result.put("skipped", skipped);
        result.put("releasedSeats", releasedSeats);
        return result;
    }

    /** 按场次放映结束时间或支付时限判定过期订单（不再仅依赖 expire_time） */
    private List<Orders> selectExpiredOrders() {
        return ordersMapper.selectList(Wrappers.<Orders>lambdaQuery()
                .in(Orders::getOrderStatus, OrderStatusEnum.PENDING_PAY.getCode(),
                        OrderStatusEnum.PAID.getCode(), OrderStatusEnum.CANCELLED.getCode())
                .orderByAsc(Orders::getCreateTime))
                .stream()
                .filter(o -> computeExpireReason(o) != null)
                .toList();
    }

    @Override
    public String computeDeleteLockReason(Orders order) {
        int status = order.getOrderStatus() == null ? 0 : order.getOrderStatus();
        if (status == OrderStatusEnum.PAID.getCode()) {
            if (hasPendingRefund(order)) {
                return "该订单有审核中的退票申请，禁止删除";
            }
            if (!isScheduleEnded(order)) {
                return "已支付且场次尚未结束，请先退票后再删除";
            }
            return null;
        }
        if (status == OrderStatusEnum.PENDING_PAY.getCode() && hasFinancialRecords(order)) {
            return "该订单已有支付/出票/退款记录，禁止删除";
        }
        return null;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> deleteOrdersByAdmin(List<Long> orderIds) {
        int deleted = 0;
        int skipped = 0;
        int releasedSeats = 0;
        List<String> reasons = new ArrayList<>();
        LinkedHashSet<Long> uniqueIds = new LinkedHashSet<>(orderIds == null ? List.of() : orderIds);
        for (Long id : uniqueIds) {
            if (id == null) {
                continue;
            }
            Orders order = ordersMapper.selectById(id);
            if (order == null) {
                skipped++;
                reasons.add("订单 #" + id + "：不存在或已删除");
                continue;
            }
            String lockReason = computeDeleteLockReason(order);
            if (lockReason != null) {
                skipped++;
                reasons.add(order.getOrderNo() + "：" + lockReason);
                continue;
            }
            int status = order.getOrderStatus() == null ? 0 : order.getOrderStatus();
            if (status == OrderStatusEnum.PENDING_PAY.getCode()) {
                releasedSeats += (int) nvl(scheduleSeatMapper.selectCount(Wrappers.<ScheduleSeat>lambdaQuery()
                        .eq(ScheduleSeat::getOrderId, order.getId())
                        .eq(ScheduleSeat::getStatus, SeatStatusEnum.LOCKED.getCode())));
                cancelOrderInternal(order, "订单已删除",
                        "订单 " + order.getOrderNo() + " 已删除，锁定座位与优惠券已释放。");
            }
            // 仅逻辑删除未支付占位支付记录；已支付的支付、出票、退款记录保留用于对账
            paymentRecordMapper.delete(Wrappers.<PaymentRecord>lambdaQuery()
                    .eq(PaymentRecord::getOrderNo, order.getOrderNo())
                    .eq(PaymentRecord::getPayStatus, 0));
            orderItemMapper.delete(Wrappers.<OrderItem>lambdaQuery()
                    .eq(OrderItem::getOrderId, order.getId()));
            ordersMapper.deleteById(order.getId());
            deleted++;
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("deletedCount", deleted);
        result.put("skipped", skipped);
        result.put("releasedSeats", releasedSeats);
        result.put("reasons", reasons);
        return result;
    }

    private boolean hasPendingRefund(Orders order) {
        return nvl(refundRecordMapper.selectCount(Wrappers.<RefundRecord>lambdaQuery()
                .eq(RefundRecord::getOrderNo, order.getOrderNo())
                .eq(RefundRecord::getRefundStatus, 0))) > 0;
    }

    /** 订单过期原因：优先按场次放映结束时间，其次按支付超时；已退票/已完成不参与 */
    private String computeExpireReason(Orders order) {
        int status = order.getOrderStatus() == null ? 0 : order.getOrderStatus();
        LocalDateTime now = LocalDateTime.now();
        if (status == OrderStatusEnum.PENDING_PAY.getCode() || status == OrderStatusEnum.PAID.getCode()) {
            LocalDateTime end = effectiveScheduleEnd(order);
            if (end != null && !now.isBefore(end)) {
                return "场次已于 " + end.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")) + " 结束";
            }
            if (status == OrderStatusEnum.PENDING_PAY.getCode()
                    && order.getExpireTime() != null && now.isAfter(order.getExpireTime())) {
                return "支付超时未付款";
            }
        } else if (status == OrderStatusEnum.CANCELLED.getCode()
                && order.getExpireTime() != null && now.isAfter(order.getExpireTime())) {
            return "已取消且支付时限已过";
        }
        return null;
    }

    /** 场次结束时间：优先 end_time，缺失时按影片时长兜底 */
    private LocalDateTime effectiveScheduleEnd(Orders order) {
        if (order.getScheduleId() == null) {
            return null;
        }
        Schedule schedule = scheduleMapper.selectById(order.getScheduleId());
        if (schedule == null || schedule.getStartTime() == null) {
            return null;
        }
        LocalDateTime end = schedule.getEndTime();
        if (end == null) {
            Movie movie = schedule.getMovieId() == null ? null : movieMapper.selectById(schedule.getMovieId());
            int duration = movie == null || movie.getDuration() == null ? 120 : movie.getDuration();
            end = schedule.getStartTime().plusMinutes(duration);
        }
        return end;
    }

    private boolean hasFinancialRecords(Orders order) {
        if (nvl(paymentRecordMapper.selectCount(Wrappers.<PaymentRecord>lambdaQuery()
                .eq(PaymentRecord::getOrderNo, order.getOrderNo())
                .eq(PaymentRecord::getPayStatus, 1))) > 0) {
            return true;
        }
        if (nvl(ticketMapper.selectCount(Wrappers.<Ticket>lambdaQuery()
                .eq(Ticket::getOrderId, order.getId()))) > 0) {
            return true;
        }
        return nvl(refundRecordMapper.selectCount(Wrappers.<RefundRecord>lambdaQuery()
                .eq(RefundRecord::getOrderNo, order.getOrderNo()))) > 0;
    }

    private long nvl(Long v) {
        return v == null ? 0 : v;
    }

    /** 场次是否已结束：优先使用 end_time，缺失时按影片时长兜底 */
    private boolean isScheduleEnded(Orders order) {
        LocalDateTime end = effectiveScheduleEnd(order);
        return end != null && !LocalDateTime.now().isBefore(end);
    }

    private void cancelOrderInternal(Orders order) {
        cancelOrderInternal(order, "订单自动取消",
                "订单 " + order.getOrderNo() + " 因超时未支付已取消，锁定座位已释放。");
    }

    private void cancelOrderInternal(Orders order, String messageTitle, String messageContent) {
        LocalDateTime now = LocalDateTime.now();
        Orders update = new Orders();
        update.setId(order.getId());
        update.setOrderStatus(OrderStatusEnum.CANCELLED.getCode());
        update.setCancelTime(now);
        ordersMapper.updateById(update);

        OrderItem itemUpdate = new OrderItem();
        itemUpdate.setStatus(2);
        orderItemMapper.update(itemUpdate, Wrappers.<OrderItem>lambdaQuery()
                .eq(OrderItem::getOrderId, order.getId())
                .eq(OrderItem::getStatus, 1));

        // 订单关联锁座释放为可选状态
        scheduleSeatMapper.releaseOrderLocks(order.getId());

        // 取消 / 超时退回已核销的优惠券（未用券时受影响行数为 0）
        couponService.releaseByOrderNo(order.getOrderNo());

        sysMessageService.send(order.getUserId(), messageTitle, messageContent, 1, order.getOrderNo());
        log.info("订单已取消并释放座位: orderNo={}", order.getOrderNo());
    }

    private PageResult<OrderVO> toPageResult(IPage<Orders> page) {
        ticketService.expireOverdueTickets();
        List<OrderVO> records = page.getRecords().stream().map(this::buildOrderVO).toList();
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    private Orders requireOrder(String orderNo) {
        Orders order = ordersMapper.selectOne(Wrappers.<Orders>lambdaQuery()
                .eq(Orders::getOrderNo, orderNo)
                .last("LIMIT 1"));
        if (order == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "订单不存在");
        }
        return order;
    }

    /** 订单所属场次的影院 ID（订单 → schedule.cinema_id） */
    private Long resolveOrderCinemaId(Orders order) {
        if (order.getScheduleId() == null) {
            return null;
        }
        Schedule schedule = scheduleMapper.selectById(order.getScheduleId());
        return schedule == null ? null : schedule.getCinemaId();
    }

    /** 影院维度过滤：限定订单所属场次的影院；cinemaId 为 null（全域管理员）时不追加条件 */
    private LambdaQueryWrapper<Orders> applyCinemaScope(LambdaQueryWrapper<Orders> wrapper, Long cinemaId) {
        return wrapper.apply(cinemaId != null,
                "schedule_id IN (SELECT sc.id FROM schedule sc WHERE sc.deleted = 0 AND sc.cinema_id = {0})",
                cinemaId);
    }

    private OrderVO buildOrderVO(Orders order) {
        OrderVO vo = new OrderVO();
        vo.setId(order.getId());
        vo.setOrderNo(order.getOrderNo());
        vo.setUserId(order.getUserId());
        vo.setScheduleId(order.getScheduleId());
        vo.setTotalAmount(order.getTotalAmount());
        vo.setOriginalAmount(order.getOriginalAmount() == null ? order.getTotalAmount() : order.getOriginalAmount());
        vo.setPayAmount(order.getPayAmount());
        vo.setRefundAmount(order.getRefundAmount());
        vo.setDiscountAmount(order.getDiscountAmount() == null ? BigDecimal.ZERO : order.getDiscountAmount());
        vo.setCouponId(order.getCouponId());
        vo.setUserCouponId(order.getUserCouponId());
        if (order.getCouponId() != null) {
            Coupon coupon = couponMapper.selectById(order.getCouponId());
            vo.setCouponName(coupon == null ? "优惠券" : coupon.getName());
        }
        vo.setOrderStatus(order.getOrderStatus());
        String expireReason = computeExpireReason(order);
        vo.setExpired(expireReason != null);
        vo.setExpireReason(expireReason);
        String deleteLockReason = computeDeleteLockReason(order);
        vo.setDeletable(deleteLockReason == null);
        vo.setDeleteLockReason(deleteLockReason);
        vo.setPayStatus(order.getPayStatus());
        vo.setPayTime(order.getPayTime());
        vo.setCancelTime(order.getCancelTime());
        vo.setExpireTime(order.getExpireTime());
        vo.setRefundTime(order.getRefundTime());
        vo.setRemark(order.getRemark());
        vo.setCreateTime(order.getCreateTime());

        Schedule schedule = scheduleMapper.selectById(order.getScheduleId());
        if (schedule != null) {
            vo.setMovieId(schedule.getMovieId());
            vo.setStartTime(schedule.getStartTime());
            vo.setEndTime(schedule.getEndTime());
            Movie movie = movieMapper.selectById(schedule.getMovieId());
            Cinema cinema = cinemaMapper.selectById(schedule.getCinemaId());
            Hall hall = hallMapper.selectById(schedule.getHallId());
            vo.setMovieName(movie == null ? null : movie.getName());
            vo.setPosterUrl(movie == null ? null : movie.getPosterUrl());
            vo.setCinemaName(cinema == null ? null : cinema.getName());
            vo.setHallName(hall == null ? null : hall.getName());
        }
        vo.setItems(orderItemMapper.selectList(Wrappers.<OrderItem>lambdaQuery()
                .eq(OrderItem::getOrderId, order.getId())
                .orderByAsc(OrderItem::getSeatCode)));
        vo.setTickets(ticketMapper.selectList(Wrappers.<Ticket>lambdaQuery()
                .eq(Ticket::getOrderId, order.getId())
                .orderByAsc(Ticket::getSeatCode)));
        vo.setPayment(paymentRecordMapper.selectOne(Wrappers.<PaymentRecord>lambdaQuery()
                .eq(PaymentRecord::getOrderNo, order.getOrderNo())
                .orderByDesc(PaymentRecord::getId)
                .last("LIMIT 1")));
        return vo;
    }
}
