package com.zlf.gametrade.order.entity;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 交易评价实体（对应表 trade_review_zlf，一单一评）。
 *
 * <p>项目：game-account-platform-zlf　作者：zlf　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
@Data
public class TradeReviewZlf implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 评价编号 */
    private Long id;

    /** 订单编号（唯一，保证一单一评） */
    private String orderNo;

    /** 账号商品编号 */
    private Long accountId;

    /** 评价人（买家）用户编号 */
    private Long reviewerId;

    /** 被评价人（卖家）用户编号 */
    private Long targetUserId;

    /** 评分 1~5 */
    private Integer rating;

    /** 评价内容 */
    private String content;

    /** 是否匿名：0 否 / 1 是 */
    private Integer anonymous;

    /** 评价时间 */
    private LocalDateTime createTime;
}
