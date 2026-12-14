package com.zlf.gametrade.product.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 游戏账号商品实体（对应表 game_account_zlf，核心商品表）。
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
@Data
public class GameAccountZlf {

    /** 账号商品编号 */
    private Long id;

    /** 挂售编号（业务唯一编号，ZL 前缀，由 IdUtils.listingNo() 生成） */
    private String listingNo;

    /** 卖家用户编号 */
    private Long sellerId;

    /** 游戏编号 */
    private Long gameId;

    /** 游戏分类编号（冗余，便于检索） */
    private Long categoryId;

    /** 游戏大区/服务器 */
    private String serverName;

    /** 平台：安卓 / iOS / PC / 全平台 */
    private String platform;

    /** 账号标题 */
    private String title;

    /** 账号详细描述 */
    private String description;

    /** 账号等级 */
    private Integer accountLevel;

    /** 段位/战力描述 */
    private String rankTitle;

    /** 英雄/角色数量 */
    private Integer heroCount;

    /** 皮肤数量 */
    private Integer skinCount;

    /** 出售价格（元） */
    private BigDecimal salePrice;

    /** 日租价格（元/天） */
    private BigDecimal rentPrice;

    /** 租赁押金（元） */
    private BigDecimal deposit;

    /** 交易类型：SALE 出售 / RENT 出租 / BOTH 均可 */
    private String tradeType;

    /** 卖家自行挂出的外部展示/交易链接 */
    private String externalLink;

    /** 联系方式类型：WECHAT / QQ / PHONE */
    private String contactType;

    /** 联系方式内容 */
    private String contactValue;

    /** 账号截图（JSON 数组文本） */
    private String images;

    /** 标签（逗号分隔） */
    private String tags;

    /** 审核状态：WAIT 待审核 / PASS 通过 / REJECT 驳回 */
    private String auditStatus;

    /** 审核意见 */
    private String auditRemark;

    /** 商品状态：WAIT_AUDIT/ON_SALE/LOCKED/SOLD/OFFLINE */
    private String status;

    /** 锁定该账号的订单编号 */
    private String lockedOrderNo;

    /** 账号综合评分（1~5） */
    private BigDecimal rating;

    /** 评价次数 */
    private Integer ratingCount;

    /** 浏览数量 */
    private Integer viewCount;

    /** 收藏数量 */
    private Integer favoriteCount;

    /** 发布时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;

    /** 逻辑删除：0 未删除 / 1 已删除 */
    private Integer deleted;
}
