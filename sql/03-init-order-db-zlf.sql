-- =============================================================================
-- 03 订单服务数据库初始化（game_order_zlf）
-- 项目：game-account-platform-zlf    作者/创建标识：zlf    案例：WEFW-XYES
-- =============================================================================
USE `game_order_zlf`;
SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS `order_operation_log_zlf`;
DROP TABLE IF EXISTS `order_notification_zlf`;
DROP TABLE IF EXISTS `trade_review_zlf`;
DROP TABLE IF EXISTS `trade_order_zlf`;
SET FOREIGN_KEY_CHECKS = 1;

-- -----------------------------------------------------------------------------
-- 订单信息表（trade_order_zlf）
-- 订单只保存商品快照（名称/游戏/价格），跨服务通过编号逻辑关联，不建跨库外键
-- 状态：PENDING_PAYMENT 待付款 -> PAID 已付款 -> COMPLETED 已完成 / CANCELLED 已取消
-- -----------------------------------------------------------------------------
CREATE TABLE `trade_order_zlf`
(
    `id`             BIGINT         NOT NULL AUTO_INCREMENT COMMENT '订单主键',
    `order_no`       VARCHAR(32)    NOT NULL COMMENT '订单业务编号',
    `buyer_id`       BIGINT         NOT NULL COMMENT '买家用户编号',
    `seller_id`      BIGINT         NOT NULL COMMENT '卖家用户编号',
    `account_id`     BIGINT         NOT NULL COMMENT '账号商品编号',
    `account_title`  VARCHAR(100)   NOT NULL COMMENT '账号标题快照',
    `game_name`      VARCHAR(50)             DEFAULT NULL COMMENT '游戏名称快照',
    `trade_type`     VARCHAR(10)    NOT NULL COMMENT '交易类型：SALE 购买 / RENT 租赁',
    `rent_days`      INT            NOT NULL DEFAULT 0 COMMENT '租赁天数（购买订单为 0）',
    `unit_price`     DECIMAL(10, 2) NOT NULL COMMENT '单价：出售价 或 日租价',
    `deposit`        DECIMAL(10, 2) NOT NULL DEFAULT 0.00 COMMENT '押金（租赁订单）',
    `amount`         DECIMAL(10, 2) NOT NULL COMMENT '订单总金额（服务端计算，不信任客户端提交）',
    `status`         VARCHAR(20)    NOT NULL DEFAULT 'PENDING_PAYMENT' COMMENT '订单状态',
    `pay_method`     VARCHAR(20)             DEFAULT NULL COMMENT '支付方式：MOCK 模拟支付 / BALANCE 模拟余额',
    `pay_time`       DATETIME                DEFAULT NULL COMMENT '支付时间',
    `finish_time`    DATETIME                DEFAULT NULL COMMENT '完成时间',
    `cancel_reason`  VARCHAR(200)            DEFAULT NULL COMMENT '取消原因',
    `rent_start_date` DATE                   DEFAULT NULL COMMENT '租赁开始日期',
    `rent_end_date`   DATE                   DEFAULT NULL COMMENT '租赁结束日期',
    `buyer_name`     VARCHAR(50)             DEFAULT NULL COMMENT '买家用户名快照',
    `seller_name`    VARCHAR(50)             DEFAULT NULL COMMENT '卖家用户名快照',
    `create_time`    DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`    DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_order_no_zlf` (`order_no`),
    KEY `idx_order_buyer_zlf` (`buyer_id`),
    KEY `idx_order_seller_zlf` (`seller_id`),
    KEY `idx_order_account_zlf` (`account_id`),
    KEY `idx_order_status_zlf` (`status`),
    KEY `idx_order_create_time_zlf` (`create_time`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='订单信息表 | 项目:game-account-platform-zlf | 作者:zlf | 案例:WEFW-XYES';

-- -----------------------------------------------------------------------------
-- 交易评价表（trade_review_zlf）：扩展功能，评价后同步卖家信用分与账号评分
-- -----------------------------------------------------------------------------
CREATE TABLE `trade_review_zlf`
(
    `id`             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '评价编号',
    `order_no`       VARCHAR(32)  NOT NULL COMMENT '订单编号',
    `account_id`     BIGINT       NOT NULL COMMENT '账号商品编号',
    `reviewer_id`    BIGINT       NOT NULL COMMENT '评价人（买家）用户编号',
    `target_user_id` BIGINT       NOT NULL COMMENT '被评价人（卖家）用户编号',
    `rating`         TINYINT      NOT NULL COMMENT '评分 1~5',
    `content`        VARCHAR(500)          DEFAULT NULL COMMENT '评价内容',
    `anonymous`      TINYINT      NOT NULL DEFAULT 0 COMMENT '是否匿名：0 否 / 1 是',
    `create_time`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '评价时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_review_order_zlf` (`order_no`),
    KEY `idx_review_account_zlf` (`account_id`),
    KEY `idx_review_target_zlf` (`target_user_id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='交易评价表 | 项目:game-account-platform-zlf | 作者:zlf | 案例:WEFW-XYES';

-- -----------------------------------------------------------------------------
-- 站内通知表（order_notification_zlf）：扩展功能
-- -----------------------------------------------------------------------------
CREATE TABLE `order_notification_zlf`
(
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '通知编号',
    `user_id`     BIGINT       NOT NULL COMMENT '接收用户编号',
    `title`       VARCHAR(100) NOT NULL COMMENT '通知标题',
    `content`     VARCHAR(500)          DEFAULT NULL COMMENT '通知内容',
    `type`        VARCHAR(30)  NOT NULL COMMENT '通知类型：ORDER_CREATED / ORDER_PAID / ORDER_CANCELLED / ORDER_COMPLETED / REVIEW',
    `order_no`    VARCHAR(32)           DEFAULT NULL COMMENT '关联订单编号',
    `read_flag`   TINYINT      NOT NULL DEFAULT 0 COMMENT '是否已读：0 未读 / 1 已读',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_notification_user_read_zlf` (`user_id`, `read_flag`),
    KEY `idx_notification_order_zlf` (`order_no`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='站内通知表 | 项目:game-account-platform-zlf | 作者:zlf | 案例:WEFW-XYES';

-- -----------------------------------------------------------------------------
-- 订单操作日志表（order_operation_log_zlf）：记录状态流转，便于核对补偿
-- -----------------------------------------------------------------------------
CREATE TABLE `order_operation_log_zlf`
(
    `id`            BIGINT      NOT NULL AUTO_INCREMENT COMMENT '日志编号',
    `order_no`      VARCHAR(32) NOT NULL COMMENT '订单编号',
    `operator_id`   BIGINT               DEFAULT NULL COMMENT '操作人用户编号',
    `operator_role` VARCHAR(20)          DEFAULT NULL COMMENT '操作人角色',
    `action`        VARCHAR(50) NOT NULL COMMENT '操作类型：CREATE / PAY / CANCEL / CONFIRM / REVIEW / COMPENSATE',
    `before_status` VARCHAR(20)          DEFAULT NULL COMMENT '变更前状态',
    `after_status`  VARCHAR(20)          DEFAULT NULL COMMENT '变更后状态',
    `remark`        VARCHAR(200)         DEFAULT NULL COMMENT '备注说明',
    `create_time`   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
    PRIMARY KEY (`id`),
    KEY `idx_operlog_order_zlf` (`order_no`),
    KEY `idx_operlog_time_zlf` (`create_time`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='订单操作日志表 | 项目:game-account-platform-zlf | 作者:zlf | 案例:WEFW-XYES';

-- =============================================================================
-- 初始化数据：历史已完成订单（账号 5 已售出）
-- =============================================================================
INSERT INTO `trade_order_zlf` (`id`, `order_no`, `buyer_id`, `seller_id`, `account_id`, `account_title`, `game_name`,
                               `trade_type`, `rent_days`, `unit_price`, `deposit`, `amount`, `status`, `pay_method`,
                               `pay_time`, `finish_time`, `buyer_name`, `seller_name`, `create_time`)
VALUES (1, 'ZG20260106100000000001', 4, 2, 5, '崩坏：星穹铁道 全限定角色 满命黄泉', '崩坏：星穹铁道', 'SALE', 0,
        1588.00, 0.00, 1588.00, 'COMPLETED', 'MOCK', '2026-01-06 10:05:00', '2026-01-06 10:20:00',
        'buyer01', 'seller01', '2026-01-06 10:00:00');

-- 历史已取消订单（账号 2 仍未售出）
INSERT INTO `trade_order_zlf` (`id`, `order_no`, `buyer_id`, `seller_id`, `account_id`, `account_title`, `game_name`,
                               `trade_type`, `rent_days`, `unit_price`, `deposit`, `amount`, `status`, `cancel_reason`,
                               `buyer_name`, `seller_name`, `create_time`)
VALUES (2, 'ZG20260107110000000002', 5, 2, 2, '英雄联盟 全英雄 156 皮肤 钻石一段位', '英雄联盟', 'SALE', 0,
        1888.00, 0.00, 1888.00, 'CANCELLED', '买家临时改变购买计划', 'buyer02', 'seller01', '2026-01-07 11:00:00');

-- 初始化评价
INSERT INTO `trade_review_zlf` (`order_no`, `account_id`, `reviewer_id`, `target_user_id`, `rating`, `content`,
                                `anonymous`, `create_time`)
VALUES ('ZG20260106100000000001', 5, 4, 2, 5, '账号与描述一致，卖家配合换绑，交易非常顺利！', 0,
        '2026-01-06 10:25:00');

-- 初始化通知
INSERT INTO `order_notification_zlf` (`user_id`, `title`, `content`, `type`, `order_no`, `read_flag`, `create_time`)
VALUES (2, '交易完成通知', '订单 ZG20260106100000000001 已完成，买家给出售家好评（5 分）。', 'ORDER_COMPLETED',
        'ZG20260106100000000001', 1, '2026-01-06 10:20:00'),
       (2, '订单已取消通知', '订单 ZG20260107110000000002 已被买家取消，账号商品已恢复在售。', 'ORDER_CANCELLED',
        'ZG20260107110000000002', 0, '2026-01-07 11:05:00');

-- 初始化订单操作日志
INSERT INTO `order_operation_log_zlf` (`order_no`, `operator_id`, `operator_role`, `action`, `before_status`,
                                       `after_status`, `remark`, `create_time`)
VALUES ('ZG20260106100000000001', 4, 'USER', 'CREATE', NULL, 'PENDING_PAYMENT', '创建订单并锁定账号', '2026-01-06 10:00:00'),
       ('ZG20260106100000000001', 4, 'USER', 'PAY', 'PENDING_PAYMENT', 'PAID', '模拟支付成功', '2026-01-06 10:05:00'),
       ('ZG20260106100000000001', 4, 'USER', 'CONFIRM', 'PAID', 'COMPLETED', '确认交易完成，账号售出', '2026-01-06 10:20:00'),
       ('ZG20260107110000000002', 5, 'USER', 'CREATE', NULL, 'PENDING_PAYMENT', '创建订单并锁定账号', '2026-01-07 11:00:00'),
       ('ZG20260107110000000002', 5, 'USER', 'CANCEL', 'PENDING_PAYMENT', 'CANCELLED', '买家取消订单，账号恢复在售', '2026-01-07 11:05:00');
