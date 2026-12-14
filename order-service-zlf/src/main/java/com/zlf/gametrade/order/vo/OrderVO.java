package com.zlf.gametrade.order.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 订单列表/详情基础视图对象。
 *
 * <p>项目：game-account-platform-zlf　作者：zlf　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
@Data
@Schema(description = "订单信息")
public class OrderVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Schema(description = "订单主键", example = "1")
    private Long id;

    @Schema(description = "订单编号", example = "ZG20260106100000000001")
    private String orderNo;

    @Schema(description = "买家用户编号", example = "4")
    private Long buyerId;

    @Schema(description = "买家名称快照", example = "buyer01")
    private String buyerName;

    @Schema(description = "卖家用户编号", example = "2")
    private Long sellerId;

    @Schema(description = "卖家名称快照", example = "seller01")
    private String sellerName;

    @Schema(description = "账号商品编号", example = "5")
    private Long accountId;

    @Schema(description = "账号标题快照", example = "崩坏：星穹铁道 全限定角色 满命黄泉")
    private String accountTitle;

    @Schema(description = "游戏名称快照", example = "崩坏：星穹铁道")
    private String gameName;

    @Schema(description = "交易类型：SALE / RENT", example = "SALE")
    private String tradeType;

    @Schema(description = "交易类型文本：购买 / 租赁", example = "购买")
    private String tradeTypeText;

    @Schema(description = "租赁天数（购买订单为 0）", example = "0")
    private Integer rentDays;

    @Schema(description = "单价：出售价或日租价", example = "1588.00")
    private BigDecimal unitPrice;

    @Schema(description = "押金（租赁订单）", example = "0.00")
    private BigDecimal deposit;

    @Schema(description = "订单总金额（服务端计算）", example = "1588.00")
    private BigDecimal amount;

    @Schema(description = "订单状态：PENDING_PAYMENT / PAID / COMPLETED / CANCELLED", example = "COMPLETED")
    private String status;

    @Schema(description = "订单状态文本", example = "已完成")
    private String statusText;

    @Schema(description = "支付方式", example = "MOCK")
    private String payMethod;

    @Schema(description = "支付时间", example = "2026-01-06 10:05:00")
    private LocalDateTime payTime;

    @Schema(description = "完成时间", example = "2026-01-06 10:20:00")
    private LocalDateTime finishTime;

    @Schema(description = "取消原因", example = "买家临时改变购买计划")
    private String cancelReason;

    @Schema(description = "租赁开始日期", example = "2026-01-06")
    private LocalDate rentStartDate;

    @Schema(description = "租赁结束日期", example = "2026-01-09")
    private LocalDate rentEndDate;

    @Schema(description = "创建时间", example = "2026-01-06 10:00:00")
    private LocalDateTime createTime;
}
