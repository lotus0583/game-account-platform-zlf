package com.zlf.gametrade.product.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 账号举报展示对象（管理员，商品服务）。
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
@Data
@Schema(description = "账号举报展示对象")
public class ReportVO {

    @Schema(description = "举报编号", example = "1")
    private Long id;

    @Schema(description = "账号商品编号", example = "2")
    private Long accountId;

    @Schema(description = "账号商品标题", example = "英雄联盟 全英雄 156 皮肤 钻石一段位")
    private String accountTitle;

    @Schema(description = "举报人用户编号", example = "5")
    private Long reporterId;

    @Schema(description = "举报人昵称", example = "原神旅行者")
    private String reporterName;

    @Schema(description = "举报类型", example = "虚假信息")
    private String reportType;

    @Schema(description = "举报说明")
    private String content;

    @Schema(description = "处理状态：PENDING / HANDLED", example = "PENDING")
    private String status;

    @Schema(description = "处理说明")
    private String handleRemark;

    @Schema(description = "举报时间", example = "2026-01-05 12:00:00")
    private LocalDateTime createTime;
}
