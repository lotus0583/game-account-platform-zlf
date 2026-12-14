package com.zlf.gametrade.user.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户登录日志实体，对应数据库表 {@code user_login_log_zlf}。
 *
 * <p>项目：基于微服务的游戏账号交易平台（game-account-platform-zlf）<br>
 * 作者：zlf　|　案例编号：WEFW-XYES</p>
 *
 * <p>登录成功与失败（用户不存在、密码错误、账号禁用）均记录，便于安全审计。</p>
 *
 * @author zlf
 */
@Data
public class UserLoginLogZlf {

    /** 日志编号 */
    private Long id;

    /** 用户编号（登录失败时可能为空） */
    private Long userId;

    /** 登录用户名 */
    private String username;

    /** 登录 IP */
    private String loginIp;

    /** 浏览器/客户端标识 */
    private String userAgent;

    /** 是否成功：1 成功 / 0 失败 */
    private Integer success;

    /** 失败原因 */
    private String failReason;

    /** 登录时间 */
    private LocalDateTime loginTime;
}
