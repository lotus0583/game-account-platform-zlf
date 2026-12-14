package com.zlf.gametrade.product.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 游戏信息展示对象（商品服务）。
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
@Data
@Schema(description = "游戏信息展示对象")
public class GameVO {

    @Schema(description = "游戏编号", example = "1")
    private Long id;

    @Schema(description = "分类编号", example = "1")
    private Long categoryId;

    @Schema(description = "分类名称", example = "MOBA 竞技")
    private String categoryName;

    @Schema(description = "游戏名称", example = "王者荣耀")
    private String name;

    @Schema(description = "发行商", example = "腾讯游戏")
    private String publisher;

    @Schema(description = "支持平台（逗号分隔）", example = "安卓,iOS")
    private String platforms;

    @Schema(description = "游戏简介")
    private String description;

    @Schema(description = "封面图地址")
    private String coverUrl;

    @Schema(description = "热度值", example = "98")
    private Integer hotScore;

    @Schema(description = "状态：1 上架 / 0 下架", example = "1")
    private Integer status;

    @Schema(description = "状态文本", example = "上架")
    private String statusText;

    @Schema(description = "创建时间", example = "2026-01-04 10:00:00")
    private LocalDateTime createTime;
}
