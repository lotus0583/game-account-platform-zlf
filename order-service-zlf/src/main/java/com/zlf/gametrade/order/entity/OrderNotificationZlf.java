package com.zlf.gametrade.order.entity;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 站内通知实体（对应表 order_notification_zlf）。
 *
 * <p>项目：game-account-platform-zlf　作者：zlf　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
@Data
public class OrderNotificationZlf implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 通知编号 */
    private Long id;

    /** 接收用户编号 */
    private Long userId;

    /** 通知标题 */
    private String title;

    /** 通知内容 */
    private String content;

    /** 通知类型：ORDER_CREATED / ORDER_PAID / ORDER_CANCELLED / ORDER_COMPLETED / REVIEW */
    private String type;

    /** 关联订单编号 */
    private String orderNo;

    /** 是否已读：0 未读 / 1 已读 */
    private Integer readFlag;

    /** 创建时间 */
    private LocalDateTime createTime;
}
