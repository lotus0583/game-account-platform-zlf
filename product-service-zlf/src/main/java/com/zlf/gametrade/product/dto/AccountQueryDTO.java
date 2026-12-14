package com.zlf.gametrade.product.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 账号商品分页检索条件（商品服务内部组装对象）。
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
@Data
@Schema(description = "账号商品分页检索条件")
public class AccountQueryDTO {

    @Schema(description = "页码，默认 1", example = "1")
    private Integer pageNum;

    @Schema(description = "每页条数，默认 10", example = "10")
    private Integer pageSize;

    @Schema(description = "标题关键字（模糊匹配）", example = "王者荣耀")
    private String keyword;

    @Schema(description = "游戏编号", example = "1")
    private Long gameId;

    @Schema(description = "游戏分类编号", example = "1")
    private Long categoryId;

    @Schema(description = "交易类型：SALE / RENT / BOTH", example = "BOTH")
    private String tradeType;

    @Schema(description = "平台：安卓 / iOS / PC / 全平台", example = "安卓")
    private String platform;

    @Schema(description = "最低出售价格", example = "100.00")
    private BigDecimal minPrice;

    @Schema(description = "最高出售价格", example = "5000.00")
    private BigDecimal maxPrice;

    @Schema(description = "商品状态（默认 ON_SALE；其他状态仅管理员或本人可查）", example = "ON_SALE")
    private String status;

    @Schema(description = "排序：latest / priceAsc / priceDesc / hot", example = "latest")
    private String sortBy;

    @Schema(description = "卖家编号（服务内部使用：非管理员查询非在售商品时限制为本人）", hidden = true)
    private Long sellerId;
}
