package com.zlf.gametrade.product.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 游戏信息新增/修改请求（商品服务）。
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
@Data
@Schema(description = "游戏信息新增/修改请求")
public class GameDTO {

    @Schema(description = "分类编号", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "分类编号不能为空")
    private Long categoryId;

    @Schema(description = "游戏名称", example = "王者荣耀", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "游戏名称不能为空")
    @Size(max = 50, message = "游戏名称长度不能超过 50")
    private String name;

    @Schema(description = "发行商", example = "腾讯游戏")
    @Size(max = 100, message = "发行商长度不能超过 100")
    private String publisher;

    @Schema(description = "支持平台（逗号分隔）", example = "安卓,iOS")
    @Size(max = 50, message = "支持平台长度不能超过 50")
    private String platforms;

    @Schema(description = "游戏简介")
    @Size(max = 500, message = "游戏简介长度不能超过 500")
    private String description;

    @Schema(description = "封面图地址")
    @Size(max = 500, message = "封面图地址长度不能超过 500")
    private String coverUrl;

    @Schema(description = "热度值，默认 0", example = "98")
    private Integer hotScore;

    @Schema(description = "状态：1 上架 / 0 下架，默认 1", example = "1")
    private Integer status;
}
