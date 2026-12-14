package com.zlf.gametrade.user.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 用户信息视图对象（本人/管理员查看，已过滤密码等敏感字段）。
 *
 * <p>项目：基于微服务的游戏账号交易平台（game-account-platform-zlf）<br>
 * 作者：zlf　|　案例编号：WEFW-XYES</p>
 *
 * @author zlf
 */
@Data
@Schema(description = "用户信息")
public class UserVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Schema(description = "用户编号", example = "2")
    private Long id;

    @Schema(description = "用户名", example = "seller01")
    private String username;

    @Schema(description = "昵称", example = "王者账号卖家")
    private String nickname;

    @Schema(description = "手机号", example = "13800000002")
    private String phone;

    @Schema(description = "电子邮箱", example = "seller01@zlf-game.com")
    private String email;

    @Schema(description = "头像地址")
    private String avatar;

    @Schema(description = "角色：USER 普通用户 / ADMIN 管理员", example = "USER")
    private String role;

    @Schema(description = "状态：1 启用 / 0 禁用", example = "1")
    private Integer status;

    @Schema(description = "状态文本", example = "启用")
    private String statusText;

    @Schema(description = "信用分（0~200）", example = "98")
    private Integer creditScore;

    @Schema(description = "实名认证状态：0 未认证 / 1 已认证", example = "1")
    private Integer realNameStatus;

    @Schema(description = "个人简介", example = "专业游戏账号商家")
    private String bio;

    @Schema(description = "注册时间", example = "2026-01-01 10:00:00")
    private LocalDateTime createTime;
}
