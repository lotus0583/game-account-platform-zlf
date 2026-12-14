package com.zlf.gametrade.order.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 站内通知视图对象。
 *
 * <p>项目：game-account-platform-zlf　作者：zlf　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
@Data
@Schema(description = "站内通知")
public class NotificationVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Schema(description = "通知编号", example = "1")
    private Long id;

    @Schema(description = "通知标题", example = "交易完成通知")
    private String title;

    @Schema(description = "通知内容", example = "订单 ZG... 已完成")
    private String content;

    @Schema(description = "通知类型：ORDER_CREATED / ORDER_PAID / ORDER_CANCELLED / ORDER_COMPLETED / REVIEW", example = "ORDER_COMPLETED")
    private String type;

    @Schema(description = "关联订单编号", example = "ZG20260106100000000001")
    private String orderNo;

    @Schema(description = "是否已读：0 未读 / 1 已读", example = "0")
    private Integer readFlag;

    @Schema(description = "创建时间", example = "2026-01-06 10:20:00")
    private LocalDateTime createTime;
}
