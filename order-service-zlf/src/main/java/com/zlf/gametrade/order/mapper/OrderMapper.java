package com.zlf.gametrade.order.mapper;

import com.zlf.gametrade.order.entity.TradeOrderZlf;
import com.zlf.gametrade.order.vo.OrderStatisticsVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 订单信息 Mapper（trade_order_zlf）。
 *
 * <p>项目：game-account-platform-zlf　作者：zlf　案例：WEFW-XYES</p>
 *
 * <p>状态流转统一使用条件更新（WHERE 旧状态），避免并发下重复变更。</p>
 *
 * @author zlf
 */
@Mapper
public interface OrderMapper {

    /**
     * 新增订单（主键回填）。
     *
     * @param order 订单实体
     * @return 影响行数
     */
    int insert(TradeOrderZlf order);

    /**
     * 按主键查询订单。
     */
    TradeOrderZlf selectById(@Param("id") Long id);

    /**
     * 按订单编号查询订单。
     */
    TradeOrderZlf selectByOrderNo(@Param("orderNo") String orderNo);

    /**
     * 我的订单分页查询（PageHelper 分页）。
     *
     * @param userId  当前登录用户编号
     * @param role    查询角色：BUYER / SELLER / ALL
     * @param status  订单状态（可空）
     * @param keyword 订单号或账号标题关键字（可空）
     */
    List<TradeOrderZlf> selectPage(@Param("userId") Long userId,
                                   @Param("role") String role,
                                   @Param("status") String status,
                                   @Param("keyword") String keyword);

    /**
     * 模拟支付：PENDING_PAYMENT -> PAID（条件更新）。
     *
     * @return 影响行数，0 表示状态已被并发变更
     */
    int updatePayInfo(@Param("id") Long id,
                      @Param("newStatus") String newStatus,
                      @Param("payMethod") String payMethod,
                      @Param("payTime") LocalDateTime payTime);

    /**
     * 取消订单：PENDING_PAYMENT/PAID -> CANCELLED（条件更新）。
     */
    int updateCancelInfo(@Param("id") Long id,
                         @Param("newStatus") String newStatus,
                         @Param("cancelReason") String cancelReason);

    /**
     * 确认交易：PENDING_PAYMENT/PAID -> COMPLETED（条件更新，未支付订单同时补记模拟支付信息）。
     */
    int updateFinishInfo(@Param("id") Long id,
                         @Param("newStatus") String newStatus,
                         @Param("finishTime") LocalDateTime finishTime,
                         @Param("simulatedPayTime") LocalDateTime simulatedPayTime,
                         @Param("simulatedPayMethod") String simulatedPayMethod);

    /**
     * 管理员订单统计聚合查询。
     */
    OrderStatisticsVO selectStatistics();
}
