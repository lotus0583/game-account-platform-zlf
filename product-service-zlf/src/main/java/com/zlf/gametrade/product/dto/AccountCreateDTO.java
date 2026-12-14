package com.zlf.gametrade.product.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 账号商品发布请求（商品服务）。
 *
 * <p>价格与交易方式必须匹配：SALE 要求 salePrice&gt;0，RENT 要求 rentPrice&gt;0，BOTH 两者都&gt;0；
 * 其余非法价格统一返回 2004（PRICE_ILLEGAL）。</p>
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
@Data
@Schema(description = "账号商品发布请求")
public class AccountCreateDTO {

    @Schema(description = "游戏编号", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "游戏编号不能为空")
    private Long gameId;

    @Schema(description = "游戏大区/服务器", example = "安卓 QQ 区 201 区")
    @Size(max = 50, message = "服务器名称长度不能超过 50")
    private String serverName;

    @Schema(description = "平台：安卓 / iOS / PC / 全平台", example = "安卓")
    @Size(max = 20, message = "平台长度不能超过 20")
    private String platform;

    @Schema(description = "账号标题", example = "王者荣耀 V10 全英雄 208 皮肤 荣耀王者段位",
            requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "账号标题不能为空")
    @Size(max = 100, message = "账号标题长度不能超过 100")
    private String title;

    @Schema(description = "账号详细描述")
    private String description;

    @Schema(description = "账号等级", example = "30")
    private Integer accountLevel;

    @Schema(description = "段位/战力描述", example = "荣耀王者 50 星")
    @Size(max = 50, message = "段位描述长度不能超过 50")
    private String rankTitle;

    @Schema(description = "英雄/角色数量", example = "120")
    private Integer heroCount;

    @Schema(description = "皮肤数量", example = "208")
    private Integer skinCount;

    @Schema(description = "出售价格（元），SALE/BOTH 时必须大于 0", example = "2688.00")
    private BigDecimal salePrice;

    @Schema(description = "日租价格（元/天），RENT/BOTH 时必须大于 0", example = "58.00")
    private BigDecimal rentPrice;

    @Schema(description = "租赁押金（元），不能为负，默认 0", example = "300.00")
    private BigDecimal deposit;

    @Schema(description = "交易类型：SALE 出售 / RENT 出租 / BOTH 均可",
            example = "BOTH", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "交易类型不能为空")
    private String tradeType;

    @Schema(description = "外部展示/交易链接（非空时必须以 http:// 或 https:// 开头）",
            example = "https://www.5173.com/item/ZL-game-king-0001")
    @Size(max = 500, message = "外部链接长度不能超过 500")
    private String externalLink;

    @Schema(description = "联系方式类型：WECHAT / QQ / PHONE", example = "WECHAT")
    @Size(max = 20, message = "联系方式类型长度不能超过 20")
    private String contactType;

    @Schema(description = "联系方式内容", example = "zlf_seller_01")
    @Size(max = 100, message = "联系方式内容长度不能超过 100")
    private String contactValue;

    @Schema(description = "账号截图地址列表（同时写入 images JSON 与图片明细表）")
    private List<String> images;

    @Schema(description = "标签（逗号分隔）", example = "V10,全英雄,限定皮肤")
    @Size(max = 200, message = "标签长度不能超过 200")
    private String tags;
}
