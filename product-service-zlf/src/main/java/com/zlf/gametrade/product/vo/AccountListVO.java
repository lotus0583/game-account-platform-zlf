package com.zlf.gametrade.product.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 账号商品列表展示对象（商品服务）。
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
@Data
@Schema(description = "账号商品列表展示对象")
public class AccountListVO {

    @Schema(description = "账号商品编号", example = "1")
    private Long id;

    @Schema(description = "挂售编号", example = "ZL20260104100100000001")
    private String listingNo;

    @Schema(description = "卖家用户编号", example = "2")
    private Long sellerId;

    @Schema(description = "卖家昵称", example = "王者账号卖家")
    private String sellerName;

    @Schema(description = "游戏编号", example = "1")
    private Long gameId;

    @Schema(description = "游戏名称", example = "王者荣耀")
    private String gameName;

    @Schema(description = "分类编号", example = "1")
    private Long categoryId;

    @Schema(description = "分类名称", example = "MOBA 竞技")
    private String categoryName;

    @Schema(description = "游戏大区/服务器", example = "安卓 QQ 区 201 区")
    private String serverName;

    @Schema(description = "平台", example = "安卓")
    private String platform;

    @Schema(description = "账号标题", example = "王者荣耀 V10 全英雄 208 皮肤 荣耀王者段位")
    private String title;

    @Schema(description = "交易类型：SALE / RENT / BOTH", example = "BOTH")
    private String tradeType;

    @Schema(description = "出售价格（元）", example = "2688.00")
    private BigDecimal salePrice;

    @Schema(description = "日租价格（元/天）", example = "58.00")
    private BigDecimal rentPrice;

    @Schema(description = "租赁押金（元）", example = "300.00")
    private BigDecimal deposit;

    @Schema(description = "商品状态：WAIT_AUDIT / ON_SALE / LOCKED / SOLD / OFFLINE", example = "ON_SALE")
    private String status;

    @Schema(description = "状态文本", example = "在售")
    private String statusText;

    @Schema(description = "账号等级", example = "30")
    private Integer accountLevel;

    @Schema(description = "段位/战力描述", example = "荣耀王者 50 星")
    private String rankTitle;

    @Schema(description = "英雄/角色数量", example = "120")
    private Integer heroCount;

    @Schema(description = "皮肤数量", example = "208")
    private Integer skinCount;

    @Schema(description = "账号综合评分（1~5）", example = "4.90")
    private BigDecimal rating;

    @Schema(description = "浏览数量", example = "326")
    private Integer viewCount;

    @Schema(description = "收藏数量", example = "25")
    private Integer favoriteCount;

    @Schema(description = "封面图（首张截图）")
    private String coverImage;

    @Schema(description = "审核状态：WAIT / PASS / REJECT", example = "PASS")
    private String auditStatus;

    @Schema(description = "发布时间", example = "2026-01-04 10:01:00")
    private LocalDateTime createTime;
}
