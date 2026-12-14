package com.zlf.gametrade.order.converter;

import com.zlf.gametrade.common.constant.CommonConstants;
import com.zlf.gametrade.order.entity.OrderOperationLogZlf;
import com.zlf.gametrade.order.entity.TradeOrderZlf;
import com.zlf.gametrade.order.vo.OrderDetailVO;
import com.zlf.gametrade.order.vo.OrderLogVO;
import com.zlf.gametrade.order.vo.OrderVO;

import java.util.List;
import java.util.Map;

/**
 * 订单实体 -> 视图对象转换器（含状态/交易类型/操作类型中文映射）。
 *
 * <p>项目：game-account-platform-zlf　作者：zlf　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
public final class OrderConverter {

    /** 订单状态文本映射 */
    private static final Map<String, String> STATUS_TEXT = Map.of(
            CommonConstants.ORDER_STATUS_PENDING_PAYMENT, "待付款",
            CommonConstants.ORDER_STATUS_PAID, "已付款待交易",
            CommonConstants.ORDER_STATUS_COMPLETED, "已完成",
            CommonConstants.ORDER_STATUS_CANCELLED, "已取消"
    );

    /** 交易类型文本映射 */
    private static final Map<String, String> TRADE_TYPE_TEXT = Map.of(
            CommonConstants.TRADE_TYPE_SALE, "购买",
            CommonConstants.TRADE_TYPE_RENT, "租赁",
            CommonConstants.TRADE_TYPE_BOTH, "购买/租赁"
    );

    /** 操作类型文本映射 */
    private static final Map<String, String> ACTION_TEXT = Map.of(
            "CREATE", "创建订单",
            "PAY", "模拟支付",
            "CANCEL", "取消订单",
            "CONFIRM", "确认交易",
            "REVIEW", "订单评价",
            "COMPENSATE", "补偿操作"
    );

    private OrderConverter() {
    }

    /**
     * 订单状态 -> 中文文本。
     */
    public static String statusText(String status) {
        return STATUS_TEXT.getOrDefault(status, status);
    }

    /**
     * 交易类型 -> 中文文本。
     */
    public static String tradeTypeText(String tradeType) {
        return TRADE_TYPE_TEXT.getOrDefault(tradeType, tradeType);
    }

    /**
     * 操作类型 -> 中文文本。
     */
    public static String actionText(String action) {
        return ACTION_TEXT.getOrDefault(action, action);
    }

    /**
     * 实体 -> 列表/基础 VO。
     */
    public static OrderVO toVO(TradeOrderZlf entity) {
        if (entity == null) {
            return null;
        }
        OrderVO vo = new OrderVO();
        fill(vo, entity);
        return vo;
    }

    /**
     * 实体 + 日志 + 是否已评价 -> 详情 VO。
     */
    public static OrderDetailVO toDetailVO(TradeOrderZlf entity, List<OrderLogVO> logs, Boolean reviewed) {
        if (entity == null) {
            return null;
        }
        OrderDetailVO vo = new OrderDetailVO();
        fill(vo, entity);
        vo.setLogs(logs);
        vo.setReviewed(reviewed);
        return vo;
    }

    /**
     * 操作日志实体 -> 日志 VO。
     */
    public static OrderLogVO toLogVO(OrderOperationLogZlf entity) {
        if (entity == null) {
            return null;
        }
        OrderLogVO vo = new OrderLogVO();
        vo.setAction(entity.getAction());
        vo.setActionText(actionText(entity.getAction()));
        vo.setBeforeStatus(entity.getBeforeStatus());
        vo.setAfterStatus(entity.getAfterStatus());
        vo.setRemark(entity.getRemark());
        vo.setOperatorId(entity.getOperatorId());
        vo.setOperatorRole(entity.getOperatorRole());
        vo.setCreateTime(entity.getCreateTime());
        return vo;
    }

    private static void fill(OrderVO vo, TradeOrderZlf entity) {
        vo.setId(entity.getId());
        vo.setOrderNo(entity.getOrderNo());
        vo.setBuyerId(entity.getBuyerId());
        vo.setBuyerName(entity.getBuyerName());
        vo.setSellerId(entity.getSellerId());
        vo.setSellerName(entity.getSellerName());
        vo.setAccountId(entity.getAccountId());
        vo.setAccountTitle(entity.getAccountTitle());
        vo.setGameName(entity.getGameName());
        vo.setTradeType(entity.getTradeType());
        vo.setTradeTypeText(tradeTypeText(entity.getTradeType()));
        vo.setRentDays(entity.getRentDays());
        vo.setUnitPrice(entity.getUnitPrice());
        vo.setDeposit(entity.getDeposit());
        vo.setAmount(entity.getAmount());
        vo.setStatus(entity.getStatus());
        vo.setStatusText(statusText(entity.getStatus()));
        vo.setPayMethod(entity.getPayMethod());
        vo.setPayTime(entity.getPayTime());
        vo.setFinishTime(entity.getFinishTime());
        vo.setCancelReason(entity.getCancelReason());
        vo.setRentStartDate(entity.getRentStartDate());
        vo.setRentEndDate(entity.getRentEndDate());
        vo.setCreateTime(entity.getCreateTime());
    }
}
