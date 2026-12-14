package com.zlf.gametrade.product.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 账号商品统计结果（管理员，商品服务）。
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
@Data
@Schema(description = "账号商品统计结果")
public class AccountStatisticsVO {

    @Schema(description = "商品总数", example = "6")
    private Long total;

    @Schema(description = "待审核数量", example = "1")
    private Long waitAudit;

    @Schema(description = "在售数量", example = "3")
    private Long onSale;

    @Schema(description = "已锁定数量", example = "0")
    private Long locked;

    @Schema(description = "已售出数量", example = "1")
    private Long sold;

    @Schema(description = "已下架数量", example = "1")
    private Long offline;

    @Schema(description = "今日发布数量", example = "0")
    private Long todayPublished;

    @Schema(description = "总浏览量", example = "879")
    private Long totalViewCount;

    @Schema(description = "总收藏量", example = "51")
    private Long totalFavoriteCount;

    @Schema(description = "各游戏在售数量")
    private List<GameCountVO> gameCounts;
}
