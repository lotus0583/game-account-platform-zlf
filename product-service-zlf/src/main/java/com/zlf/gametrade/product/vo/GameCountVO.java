package com.zlf.gametrade.product.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 各游戏在售账号数量（商品服务统计）。
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
@Data
@Schema(description = "各游戏在售账号数量")
public class GameCountVO {

    @Schema(description = "游戏编号", example = "1")
    private Long gameId;

    @Schema(description = "游戏名称", example = "王者荣耀")
    private String gameName;

    @Schema(description = "在售账号数量", example = "1")
    private Long count;
}
