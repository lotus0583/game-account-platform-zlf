package com.zlf.gametrade.order.entity;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 订单信息实体（对应表 trade_order_zlf）。
 *
 * <p>项目：game-account-platform-zlf　作者：zlf　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
@Data
public class TradeOrderZlf implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 订单主键 */
    private Long id;

    /** 订单业务编号（ZG 前缀，唯一） */
    private String orderNo;

    /** 买家用户编号 */
    private Long buyerId;

    /** 卖家用户编号 */
    private Long sellerId;

    /** 账号商品编号（跨服务逻辑关联，不建外键） */
    private Long accountId;

    /** 账号标题快照 */
    private String accountTitle;

    /** 游戏名称快照 */
    private String gameName;

    /** 交易类型：SALE 购买 / RENT 租赁 */
    private String tradeType;

    /** 租赁天数（购买订单为 0） */
    private Integer rentDays;

    /** 单价：出售价 或 日租价 */
    private BigDecimal unitPrice;

    /** 押金（租赁订单） */
    private BigDecimal deposit;

    /** 订单总金额（服务端计算） */
    private BigDecimal amount;

    /** 订单状态：PENDING_PAYMENT / PAID / COMPLETED / CANCELLED */
    private String status;

    /** 支付方式：MOCK / BALANCE */
    private String payMethod;

    /** 支付时间 */
    private LocalDateTime payTime;

    /** 完成时间 */
    private LocalDateTime finishTime;

    /** 取消原因 */
    private String cancelReason;

    /** 租赁开始日期 */
    private LocalDate rentStartDate;

    /** 租赁结束日期 */
    private LocalDate rentEndDate;

    /** 买家用户名快照 */
    private String buyerName;

    /** 卖家用户名快照 */
    private String sellerName;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;
}
