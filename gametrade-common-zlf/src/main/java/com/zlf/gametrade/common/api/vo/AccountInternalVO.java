package com.zlf.gametrade.common.api.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 账号商品内部查询结果（订单服务下单时使用，zlf / WEFW-XYES）。
 *
 * @author zlf
 */
@Data
@Schema(description = "账号商品内部查询结果")
public class AccountInternalVO implements Serializable {

    @Schema(description = "账号商品编号", example = "1")
    private Long id;

    @Schema(description = "挂售编号", example = "ZL20260101120000000001")
    private String listingNo;

    @Schema(description = "账号标题", example = "王者荣耀 V10 全英雄 200皮肤 安卓QQ区")
    private String title;

    @Schema(description = "游戏名称", example = "王者荣耀")
    private String gameName;

    @Schema(description = "卖家编号", example = "2")
    private Long sellerId;

    @Schema(description = "卖家昵称", example = "王者账号卖家")
    private String sellerName;

    @Schema(description = "交易类型：SALE / RENT / BOTH", example = "BOTH")
    private String tradeType;

    @Schema(description = "出售价格", example = "2688.00")
    private BigDecimal salePrice;

    @Schema(description = "日租价格", example = "58.00")
    private BigDecimal rentPrice;

    @Schema(description = "押金", example = "200.00")
    private BigDecimal deposit;

    @Schema(description = "状态：WAIT_AUDIT / ON_SALE / LOCKED / SOLD / OFFLINE", example = "ON_SALE")
    private String status;

    @Schema(description = "审核状态：WAIT / PASS / REJECT", example = "PASS")
    private String auditStatus;

    @Schema(description = "外部展示链接（卖家自行挂出）", example = "https://www.5173.com/item/123456")
    private String externalLink;
}
