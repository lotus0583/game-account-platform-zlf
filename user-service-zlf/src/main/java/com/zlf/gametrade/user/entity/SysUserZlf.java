package com.zlf.gametrade.user.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户信息实体，对应数据库表 {@code sys_user_zlf}。
 *
 * <p>项目：基于微服务的游戏账号交易平台（game-account-platform-zlf）<br>
 * 作者：zlf　|　案例编号：WEFW-XYES</p>
 *
 * <p>密码列仅存储 BCrypt 哈希值，禁止在对外接口中直接返回该实体。</p>
 *
 * @author zlf
 */
@Data
public class SysUserZlf {

    /** 用户编号 */
    private Long id;

    /** 用户名（唯一） */
    private String username;

    /** 密码哈希值（BCrypt） */
    private String password;

    /** 昵称 */
    private String nickname;

    /** 联系电话（唯一，可空） */
    private String phone;

    /** 电子邮箱 */
    private String email;

    /** 头像地址 */
    private String avatar;

    /** 角色：USER 普通用户 / ADMIN 管理员 */
    private String role;

    /** 状态：1 启用 / 0 禁用 */
    private Integer status;

    /** 信用分（初始 100，范围 0~200） */
    private Integer creditScore;

    /** 实名认证状态：0 未认证 / 1 已认证 */
    private Integer realNameStatus;

    /** 个人简介 */
    private String bio;

    /** 注册时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;

    /** 逻辑删除：0 未删除 / 1 已删除 */
    private Integer deleted;
}
