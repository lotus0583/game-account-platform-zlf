package com.zlf.gametrade.order.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 订单操作日志视图对象。
 *
 * <p>项目：game-account-platform-zlf　作者：zlf　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
@Data
@Schema(description = "订单操作日志")
public class OrderLogVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Schema(description = "操作类型：CREATE / PAY / CANCEL / CONFIRM / REVIEW / COMPENSATE", example = "CREATE")
    private String action;

    @Schema(description = "操作类型文本", example = "创建订单")
    private String actionText;

    @Schema(description = "变更前状态", example = "PENDING_PAYMENT")
    private String beforeStatus;

    @Schema(description = "变更后状态", example = "PAID")
    private String afterStatus;

    @Schema(description = "备注说明", example = "模拟支付成功")
    private String remark;

    @Schema(description = "操作人用户编号", example = "4")
    private Long operatorId;

    @Schema(description = "操作人角色", example = "USER")
    private String operatorRole;

    @Schema(description = "操作时间", example = "2026-01-06 10:05:00")
    private LocalDateTime createTime;
}
