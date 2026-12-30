package com.movie.service;

import com.movie.common.PageResult;
import com.movie.dto.CreateOrderDTO;
import com.movie.entity.Orders;
import com.movie.query.PageQuery;
import com.movie.vo.OrderVO;

import java.util.List;
import java.util.Map;

/**
 * 订单服务
 */
public interface OrderService {

    OrderVO createOrder(Long userId, CreateOrderDTO dto);

    PageResult<OrderVO> pageMyOrders(Long userId, PageQuery query, Integer orderStatus);

    PageResult<OrderVO> pageAllOrders(PageQuery query, Integer orderStatus, Boolean expiredOnly);

    OrderVO getOrderDetail(Long userId, String orderNo, boolean admin);

    /** 管理端订单详情：复用用户端组装逻辑，影院管理员仅可查看本影院订单 */
    OrderVO getAdminOrderDetail(String orderNo);

    void cancelOrderByUser(Long userId, String orderNo);

    /** 用户删除本人订单：待支付先释放座位与优惠券，已支付须先退票 */
    void deleteMyOrder(Long userId, String orderNo);

    int cancelExpiredOrders();

    /** 预览过期订单（按场次放映时间或支付时限判定，区分可清理与可归档） */
    Map<String, Object> previewExpiredOrders();

    /** 管理员处理过期订单：清理未支付占位单并归档已放映订单，保留财务记录 */
    Map<String, Object> cleanupExpiredOrders();

    /** 管理员批量删除选定订单：逐条评估删除保护，保留支付/电子票/退款记录用于对账 */
    Map<String, Object> deleteOrdersByAdmin(List<Long> orderIds);

    /** 计算订单删除锁定原因，null 表示允许删除 */
    String computeDeleteLockReason(Orders order);
}
