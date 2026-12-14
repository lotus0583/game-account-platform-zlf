package com.zlf.gametrade.product.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 账号商品发布/修改结果（商品服务）。
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
@Data
@Schema(description = "账号商品发布/修改结果")
public class AccountVO {

    @Schema(description = "账号商品编号", example = "7")
    private Long id;

    @Schema(description = "挂售编号", example = "ZL20260107120000000001")
    private String listingNo;

    @Schema(description = "账号标题", example = "王者荣耀 V10 全英雄 208 皮肤 荣耀王者段位")
    private String title;

    @Schema(description = "商品状态", example = "WAIT_AUDIT")
    private String status;

    @Schema(description = "审核状态", example = "WAIT")
    private String auditStatus;

    @Schema(description = "发布时间", example = "2026-01-07 12:00:00")
    private LocalDateTime createTime;
}
