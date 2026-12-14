package com.zlf.gametrade.user.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 用户登录结果视图对象。
 *
 * <p>项目：基于微服务的游戏账号交易平台（game-account-platform-zlf）<br>
 * 作者：zlf　|　案例编号：WEFW-XYES</p>
 *
 * @author zlf
 */
@Data
@Schema(description = "用户登录结果")
public class UserLoginVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Schema(description = "JWT 登录令牌", example = "eyJhbGciOiJIUzI1NiJ9...")
    private String token;

    @Schema(description = "令牌类型，固定为 Bearer", example = "Bearer")
    private String tokenType;

    @Schema(description = "令牌有效期（分钟）", example = "120")
    private Long expireMinutes;

    @Schema(description = "登录用户信息")
    private UserVO user;
}
