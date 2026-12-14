package com.zlf.gametrade.order.entity;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 订单操作日志实体（对应表 order_operation_log_zlf，记录状态流转与补偿）。
 *
 * <p>项目：game-account-platform-zlf　作者：zlf　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
@Data
public class OrderOperationLogZlf implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 日志编号 */
    private Long id;

    /** 订单编号 */
    private String orderNo;

    /** 操作人用户编号 */
    private Long operatorId;

    /** 操作人角色 */
    private String operatorRole;

    /** 操作类型：CREATE / PAY / CANCEL / CONFIRM / REVIEW / COMPENSATE */
    private String action;

    /** 变更前状态 */
    private String beforeStatus;

    /** 变更后状态 */
    private String afterStatus;

    /** 备注说明 */
    private String remark;

    /** 操作时间 */
    private LocalDateTime createTime;
}
