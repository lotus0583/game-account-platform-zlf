package com.zlf.gametrade.order.service;

import com.zlf.gametrade.common.result.PageResult;
import com.zlf.gametrade.order.dto.OrderCancelDTO;
import com.zlf.gametrade.order.dto.OrderCreateDTO;
import com.zlf.gametrade.order.dto.OrderPayDTO;
import com.zlf.gametrade.order.dto.OrderReviewDTO;
import com.zlf.gametrade.order.vo.OrderDetailVO;
import com.zlf.gametrade.order.vo.OrderLogVO;
import com.zlf.gametrade.order.vo.OrderStatisticsVO;
import com.zlf.gametrade.order.vo.OrderVO;

import java.util.List;

/**
 * 订单业务接口（下单、支付、取消、确认、评价、查询、统计、操作日志）。
 *
 * <p>项目：game-account-platform-zlf　作者：zlf　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
public interface OrderService {

    /**
     * 创建订单（购买/租赁）：校验买家与商品、服务端计算金额、先锁定商品再落库。
     *
     * @param dto 下单请求
     * @return 订单视图对象
     */
    OrderVO createOrder(OrderCreateDTO dto);

    /**
     * 订单详情（买家/卖家/管理员可见），含操作日志与是否已评价。
     */
    OrderDetailVO getOrderDetail(Long id);

    /**
     * 我的订单分页查询。
     *
     * @param pageNum  页码
     * @param pageSize 每页条数
     * @param role     BUYER / SELLER / ALL（默认 ALL，按当前用户过滤）
     * @param status   订单状态（可空）
     * @param keyword  订单号或账号标题关键字（可空）
     */
    PageResult<OrderVO> pageOrders(Integer pageNum, Integer pageSize, String role, String status, String keyword);

    /**
     * 模拟支付：仅买家、仅待付款订单。
     */
    void payOrder(Long id, OrderPayDTO dto);

    /**
     * 取消订单：买家或卖家，待付款/已付款可取消，取消时调用商品服务解锁。
     */
    void cancelOrder(Long id, OrderCancelDTO dto);

    /**
     * 确认交易：买家或卖家；SALE 商品售出、RENT 商品解锁恢复在售。
     */
    void confirmOrder(Long id);

    /**
     * 订单评价：仅买家、仅已完成订单、一单一评，评价后同步信用分与账号评分。
     */
    void reviewOrder(Long id, OrderReviewDTO dto);

    /**
     * 订单统计（管理员）。
     */
    OrderStatisticsVO statistics();

    /**
     * 订单操作日志（买家/卖家/管理员可见）。
     */
    List<OrderLogVO> listOrderLogs(Long id);
}
