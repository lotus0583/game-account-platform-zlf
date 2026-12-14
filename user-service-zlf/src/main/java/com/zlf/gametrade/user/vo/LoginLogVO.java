package com.zlf.gametrade.user.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 用户登录日志视图对象。
 *
 * <p>项目：基于微服务的游戏账号交易平台（game-account-platform-zlf）<br>
 * 作者：zlf　|　案例编号：WEFW-XYES</p>
 *
 * @author zlf
 */
@Data
@Schema(description = "用户登录日志")
public class LoginLogVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Schema(description = "日志编号", example = "1")
    private Long id;

    @Schema(description = "登录用户名", example = "admin")
    private String username;

    @Schema(description = "登录 IP", example = "127.0.0.1")
    private String loginIp;

    @Schema(description = "浏览器/客户端标识", example = "Mozilla/5.0 (Windows NT 10.0; Win64; x64)")
    private String userAgent;

    @Schema(description = "是否成功：1 成功 / 0 失败", example = "1")
    private Integer success;

    @Schema(description = "失败原因", example = "密码错误")
    private String failReason;

    @Schema(description = "登录时间", example = "2026-01-01 10:00:00")
    private LocalDateTime loginTime;
}
