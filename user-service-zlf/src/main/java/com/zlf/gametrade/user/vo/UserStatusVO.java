package com.zlf.gametrade.user.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 用户状态视图对象（公开查询，供商品/订单服务或前端判断用户是否有效）。
 *
 * <p>项目：基于微服务的游戏账号交易平台（game-account-platform-zlf）<br>
 * 作者：zlf　|　案例编号：WEFW-XYES</p>
 *
 * @author zlf
 */
@Data
@Schema(description = "用户状态")
public class UserStatusVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Schema(description = "用户编号", example = "2")
    private Long userId;

    @Schema(description = "状态：1 启用 / 0 禁用", example = "1")
    private Integer status;

    @Schema(description = "状态文本", example = "启用")
    private String statusText;

    @Schema(description = "是否有效（存在且状态为启用）", example = "true")
    private Boolean valid;
}
