package com.zlf.gametrade.product.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 游戏分类展示对象（商品服务）。
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
@Data
@Schema(description = "游戏分类展示对象")
public class CategoryVO {

    @Schema(description = "分类编号", example = "1")
    private Long id;

    @Schema(description = "分类名称", example = "MOBA 竞技")
    private String name;

    @Schema(description = "分类编码", example = "MOBA")
    private String code;

    @Schema(description = "分类描述", example = "多人在线战术竞技类游戏")
    private String description;

    @Schema(description = "分类图标地址")
    private String icon;

    @Schema(description = "排序值", example = "1")
    private Integer sort;

    @Schema(description = "状态：1 启用 / 0 停用", example = "1")
    private Integer status;

    @Schema(description = "状态文本", example = "启用")
    private String statusText;

    @Schema(description = "创建时间", example = "2026-01-04 10:00:00")
    private LocalDateTime createTime;
}
