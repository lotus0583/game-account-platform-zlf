package com.zlf.gametrade.order.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 订单统计视图对象（管理员）。
 *
 * <p>项目：game-account-platform-zlf　作者：zlf　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
@Data
@Schema(description = "订单统计数据")
public class OrderStatisticsVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Schema(description = "订单总数", example = "36")
    private Long totalOrders;

    @Schema(description = "待付款订单数", example = "6")
    private Long pendingPayment;

    @Schema(description = "已付款待交易订单数", example = "4")
    private Long paid;

    @Schema(description = "已完成订单数", example = "20")
    private Long completed;

    @Schema(description = "已取消订单数", example = "6")
    private Long cancelled;

    @Schema(description = "已完成订单金额合计", example = "26888.00")
    private BigDecimal totalAmount;

    @Schema(description = "今日新增订单数", example = "3")
    private Long todayOrders;

    @Schema(description = "今日已完成订单金额合计", example = "1588.00")
    private BigDecimal todayAmount;

    /**
     * 统计结果兜底：避免远程/数据库返回空值时前端展示异常。
     */
    public OrderStatisticsVO fillDefault() {
        if (totalOrders == null) {
            totalOrders = 0L;
        }
        if (pendingPayment == null) {
            pendingPayment = 0L;
        }
        if (paid == null) {
            paid = 0L;
        }
        if (completed == null) {
            completed = 0L;
        }
        if (cancelled == null) {
            cancelled = 0L;
        }
        if (totalAmount == null) {
            totalAmount = BigDecimal.ZERO;
        }
        if (todayOrders == null) {
            todayOrders = 0L;
        }
        if (todayAmount == null) {
            todayAmount = BigDecimal.ZERO;
        }
        return this;
    }
}
