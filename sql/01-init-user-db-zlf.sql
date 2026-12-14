-- =============================================================================
-- 01 用户服务数据库初始化（game_user_zlf）
-- 项目：game-account-platform-zlf    作者/创建标识：zlf    案例：WEFW-XYES
-- =============================================================================
USE `game_user_zlf`;
SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS `user_login_log_zlf`;
DROP TABLE IF EXISTS `sys_user_zlf`;
SET FOREIGN_KEY_CHECKS = 1;

-- -----------------------------------------------------------------------------
-- 用户信息表（sys_user_zlf）
-- 密码采用 BCrypt 哈希存储，不存明文；查询接口通过 VO 过滤敏感字段
-- -----------------------------------------------------------------------------
CREATE TABLE `sys_user_zlf`
(
    `id`               BIGINT       NOT NULL AUTO_INCREMENT COMMENT '用户编号',
    `username`         VARCHAR(50)  NOT NULL COMMENT '用户名（唯一）',
    `password`         VARCHAR(100) NOT NULL COMMENT '密码哈希值（BCrypt）',
    `nickname`         VARCHAR(50)  NOT NULL DEFAULT '' COMMENT '昵称',
    `phone`            VARCHAR(20)           DEFAULT NULL COMMENT '联系电话',
    `email`            VARCHAR(100)          DEFAULT NULL COMMENT '电子邮箱',
    `avatar`           VARCHAR(500)          DEFAULT NULL COMMENT '头像地址',
    `role`             VARCHAR(20)  NOT NULL DEFAULT 'USER' COMMENT '角色：USER 普通用户 / ADMIN 管理员',
    `status`           TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1 启用 / 0 禁用',
    `credit_score`     INT          NOT NULL DEFAULT 100 COMMENT '信用分（初始 100）',
    `real_name_status` TINYINT      NOT NULL DEFAULT 0 COMMENT '实名认证状态：0 未认证 / 1 已认证',
    `bio`              VARCHAR(255)          DEFAULT NULL COMMENT '个人简介',
    `create_time`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '注册时间',
    `update_time`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`          TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删除 / 1 已删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_username_zlf` (`username`),
    UNIQUE KEY `uk_user_phone_zlf` (`phone`),
    KEY `idx_user_status_zlf` (`status`),
    KEY `idx_user_role_zlf` (`role`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='用户信息表 | 项目:game-account-platform-zlf | 作者:zlf | 案例:WEFW-XYES';

-- -----------------------------------------------------------------------------
-- 用户登录日志表（user_login_log_zlf）：AOP / 业务层记录登录成功与失败
-- -----------------------------------------------------------------------------
CREATE TABLE `user_login_log_zlf`
(
    `id`          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '日志编号',
    `user_id`     BIGINT               DEFAULT NULL COMMENT '用户编号（登录失败时可能为空）',
    `username`    VARCHAR(50)          DEFAULT NULL COMMENT '登录用户名',
    `login_ip`    VARCHAR(64)          DEFAULT NULL COMMENT '登录 IP',
    `user_agent`  VARCHAR(255)         DEFAULT NULL COMMENT '浏览器/客户端标识',
    `success`     TINYINT     NOT NULL DEFAULT 1 COMMENT '是否成功：1 成功 / 0 失败',
    `fail_reason` VARCHAR(100)         DEFAULT NULL COMMENT '失败原因',
    `login_time`  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '登录时间',
    PRIMARY KEY (`id`),
    KEY `idx_loginlog_user_zlf` (`user_id`),
    KEY `idx_loginlog_time_zlf` (`login_time`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='用户登录日志表 | 项目:game-account-platform-zlf | 作者:zlf | 案例:WEFW-XYES';

-- -----------------------------------------------------------------------------
-- 初始化用户数据（统一初始密码：123456，BCrypt 哈希）
-- -----------------------------------------------------------------------------
INSERT INTO `sys_user_zlf` (`id`, `username`, `password`, `nickname`, `phone`, `email`, `role`, `status`,
                            `credit_score`, `real_name_status`, `bio`)
VALUES (1, 'admin', '$2a$10$TYxFMgfVhf3IjU6aXgBb3u9z8W02LN3C9DmcVzs8KZo3c7XLfEk1m', '平台管理员', '13800000001',
        'admin@zlf-game.com', 'ADMIN', 1, 100, 1, '负责游戏账号商品审核与用户管理（zlf）'),
       (2, 'seller01', '$2a$10$TYxFMgfVhf3IjU6aXgBb3u9z8W02LN3C9DmcVzs8KZo3c7XLfEk1m', '王者账号卖家', '13800000002',
        'seller01@zlf-game.com', 'USER', 1, 98, 1, '专业游戏账号商家，主营王者荣耀、英雄联盟账号'),
       (3, 'seller02', '$2a$10$TYxFMgfVhf3IjU6aXgBb3u9z8W02LN3C9DmcVzs8KZo3c7XLfEk1m', '手游出租小屋', '13800000003',
        'seller02@zlf-game.com', 'USER', 1, 95, 1, '支持账号日租/周租，原神、和平精英账号出租'),
       (4, 'buyer01', '$2a$10$TYxFMgfVhf3IjU6aXgBb3u9z8W02LN3C9DmcVzs8KZo3c7XLfEk1m', '王者收藏家', '13800000004',
        'buyer01@zlf-game.com', 'USER', 1, 100, 0, '喜欢收藏高段位王者荣耀账号'),
       (5, 'buyer02', '$2a$10$TYxFMgfVhf3IjU6aXgBb3u9z8W02LN3C9DmcVzs8KZo3c7XLfEk1m', '原神旅行者', '13800000005',
        'buyer02@zlf-game.com', 'USER', 1, 90, 0, '想短租原神、崩坏星穹铁道账号体验');

-- 初始化登录日志示例
INSERT INTO `user_login_log_zlf` (`user_id`, `username`, `login_ip`, `user_agent`, `success`, `fail_reason`)
VALUES (1, 'admin', '127.0.0.1', 'Mozilla/5.0 (Windows NT 10.0; Win64; x64)', 1, NULL),
       (2, 'seller01', '127.0.0.1', 'Mozilla/5.0 (Windows NT 10.0; Win64; x64)', 1, NULL),
       (4, 'buyer01', '127.0.0.1', 'PostmanRuntime/7.36.0', 0, '密码错误');
