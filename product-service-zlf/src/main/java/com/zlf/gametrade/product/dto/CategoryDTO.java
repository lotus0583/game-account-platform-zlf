package com.zlf.gametrade.product.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 游戏分类新增/修改请求（商品服务）。
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
@Data
@Schema(description = "游戏分类新增/修改请求")
public class CategoryDTO {

    @Schema(description = "分类名称", example = "MOBA 竞技", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "分类名称不能为空")
    @Size(max = 50, message = "分类名称长度不能超过 50")
    private String name;

    @Schema(description = "分类编码（唯一）", example = "MOBA", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "分类编码不能为空")
    @Size(max = 30, message = "分类编码长度不能超过 30")
    private String code;

    @Schema(description = "分类描述", example = "多人在线战术竞技类游戏")
    @Size(max = 255, message = "分类描述长度不能超过 255")
    private String description;

    @Schema(description = "分类图标地址")
    @Size(max = 500, message = "分类图标长度不能超过 500")
    private String icon;

    @Schema(description = "排序值（升序，默认 0）", example = "1")
    private Integer sort;

    @Schema(description = "状态：1 启用 / 0 停用，默认 1", example = "1")
    private Integer status;
}
