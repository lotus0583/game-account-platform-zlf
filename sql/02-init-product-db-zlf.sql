-- =============================================================================
-- 02 商品（游戏账号）服务数据库初始化（game_product_zlf）
-- 项目：game-account-platform-zlf    作者/创建标识：zlf    案例：WEFW-XYES
-- =============================================================================
USE `game_product_zlf`;
SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS `account_report_zlf`;
DROP TABLE IF EXISTS `account_favorite_zlf`;
DROP TABLE IF EXISTS `game_account_image_zlf`;
DROP TABLE IF EXISTS `game_account_zlf`;
DROP TABLE IF EXISTS `game_info_zlf`;
DROP TABLE IF EXISTS `game_category_zlf`;
SET FOREIGN_KEY_CHECKS = 1;

-- -----------------------------------------------------------------------------
-- 游戏分类表（game_category_zlf）
-- -----------------------------------------------------------------------------
CREATE TABLE `game_category_zlf`
(
    `id`          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '分类编号',
    `name`        VARCHAR(50) NOT NULL COMMENT '分类名称',
    `code`        VARCHAR(30) NOT NULL COMMENT '分类编码',
    `description` VARCHAR(255)         DEFAULT NULL COMMENT '分类描述',
    `icon`        VARCHAR(500)         DEFAULT NULL COMMENT '分类图标',
    `sort`        INT         NOT NULL DEFAULT 0 COMMENT '排序值',
    `status`      TINYINT     NOT NULL DEFAULT 1 COMMENT '状态：1 启用 / 0 停用',
    `create_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_category_code_zlf` (`code`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='游戏分类表 | 项目:game-account-platform-zlf | 作者:zlf | 案例:WEFW-XYES';

-- -----------------------------------------------------------------------------
-- 游戏信息表（game_info_zlf）
-- -----------------------------------------------------------------------------
CREATE TABLE `game_info_zlf`
(
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '游戏编号',
    `category_id` BIGINT       NOT NULL COMMENT '分类编号',
    `name`        VARCHAR(50)  NOT NULL COMMENT '游戏名称',
    `publisher`   VARCHAR(100)          DEFAULT NULL COMMENT '发行商',
    `platforms`   VARCHAR(50)           DEFAULT NULL COMMENT '支持平台（逗号分隔）',
    `description` VARCHAR(500)          DEFAULT NULL COMMENT '游戏简介',
    `cover_url`   VARCHAR(500)          DEFAULT NULL COMMENT '封面图地址',
    `hot_score`   INT          NOT NULL DEFAULT 0 COMMENT '热度值',
    `status`      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1 上架 / 0 下架',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_game_category_zlf` (`category_id`),
    KEY `idx_game_name_zlf` (`name`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='游戏信息表 | 项目:game-account-platform-zlf | 作者:zlf | 案例:WEFW-XYES';

-- -----------------------------------------------------------------------------
-- 账号商品表（game_account_zlf）
-- 商品 = 某个游戏的账号；支持出售（SALE）/ 出租（RENT）/ 均可（BOTH）
-- external_link：卖家自行挂出的外部展示/交易链接（如 5173、闲鱼等）
-- 状态流转：WAIT_AUDIT -> ON_SALE -> LOCKED -> SOLD / 回到 ON_SALE，可 OFFLINE
-- -----------------------------------------------------------------------------
CREATE TABLE `game_account_zlf`
(
    `id`              BIGINT         NOT NULL AUTO_INCREMENT COMMENT '账号商品编号',
    `listing_no`      VARCHAR(32)    NOT NULL COMMENT '挂售编号（业务唯一编号）',
    `seller_id`       BIGINT         NOT NULL COMMENT '卖家用户编号',
    `game_id`         BIGINT         NOT NULL COMMENT '游戏编号',
    `category_id`     BIGINT         NOT NULL COMMENT '游戏分类编号（冗余，便于检索）',
    `server_name`     VARCHAR(50)             DEFAULT NULL COMMENT '游戏大区/服务器',
    `platform`        VARCHAR(20)             DEFAULT NULL COMMENT '平台：安卓 / iOS / PC / 全平台',
    `title`           VARCHAR(100)   NOT NULL COMMENT '账号标题',
    `description`     TEXT                    DEFAULT NULL COMMENT '账号详细描述',
    `account_level`   INT                     DEFAULT NULL COMMENT '账号等级',
    `rank_title`      VARCHAR(50)             DEFAULT NULL COMMENT '段位/战力描述',
    `hero_count`      INT                     DEFAULT NULL COMMENT '英雄/角色数量',
    `skin_count`      INT                     DEFAULT NULL COMMENT '皮肤数量',
    `sale_price`      DECIMAL(10, 2) NOT NULL DEFAULT 0.00 COMMENT '出售价格（元）',
    `rent_price`      DECIMAL(10, 2) NOT NULL DEFAULT 0.00 COMMENT '日租价格（元/天）',
    `deposit`         DECIMAL(10, 2) NOT NULL DEFAULT 0.00 COMMENT '租赁押金（元）',
    `trade_type`      VARCHAR(10)    NOT NULL DEFAULT 'SALE' COMMENT '交易类型：SALE 出售 / RENT 出租 / BOTH 均可',
    `external_link`   VARCHAR(500)            DEFAULT NULL COMMENT '卖家自行挂出的外部展示链接',
    `contact_type`    VARCHAR(20)             DEFAULT NULL COMMENT '联系方式类型：WECHAT / QQ / PHONE',
    `contact_value`   VARCHAR(100)            DEFAULT NULL COMMENT '联系方式内容',
    `images`          TEXT                    DEFAULT NULL COMMENT '账号截图（JSON 数组）',
    `tags`            VARCHAR(200)            DEFAULT NULL COMMENT '标签（逗号分隔）',
    `audit_status`    VARCHAR(20)    NOT NULL DEFAULT 'WAIT' COMMENT '审核状态：WAIT 待审核 / PASS 通过 / REJECT 驳回',
    `audit_remark`    VARCHAR(200)            DEFAULT NULL COMMENT '审核意见',
    `status`          VARCHAR(20)    NOT NULL DEFAULT 'WAIT_AUDIT' COMMENT '商品状态：WAIT_AUDIT/ON_SALE/LOCKED/SOLD/OFFLINE',
    `locked_order_no` VARCHAR(32)             DEFAULT NULL COMMENT '锁定该账号的订单编号',
    `rating`          DECIMAL(3, 2)  NOT NULL DEFAULT 5.00 COMMENT '账号综合评分（1~5）',
    `rating_count`    INT            NOT NULL DEFAULT 0 COMMENT '评价次数',
    `view_count`      INT            NOT NULL DEFAULT 0 COMMENT '浏览数量',
    `favorite_count`  INT            NOT NULL DEFAULT 0 COMMENT '收藏数量',
    `create_time`     DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发布时间',
    `update_time`     DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`         TINYINT        NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删除 / 1 已删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_account_listing_no_zlf` (`listing_no`),
    KEY `idx_account_seller_zlf` (`seller_id`),
    KEY `idx_account_game_zlf` (`game_id`),
    KEY `idx_account_category_zlf` (`category_id`),
    KEY `idx_account_status_zlf` (`status`),
    KEY `idx_account_trade_type_zlf` (`trade_type`),
    KEY `idx_account_price_zlf` (`sale_price`),
    KEY `idx_account_create_time_zlf` (`create_time`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='账号商品表 | 项目:game-account-platform-zlf | 作者:zlf | 案例:WEFW-XYES';

-- -----------------------------------------------------------------------------
-- 账号商品图片表（game_account_image_zlf）
-- -----------------------------------------------------------------------------
CREATE TABLE `game_account_image_zlf`
(
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '图片编号',
    `account_id`  BIGINT       NOT NULL COMMENT '账号商品编号',
    `image_url`   VARCHAR(500) NOT NULL COMMENT '图片地址',
    `sort`        INT          NOT NULL DEFAULT 0 COMMENT '排序值',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_image_account_zlf` (`account_id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='账号商品图片表 | 项目:game-account-platform-zlf | 作者:zlf | 案例:WEFW-XYES';

-- -----------------------------------------------------------------------------
-- 账号收藏表（account_favorite_zlf）：扩展功能
-- -----------------------------------------------------------------------------
CREATE TABLE `account_favorite_zlf`
(
    `id`          BIGINT   NOT NULL AUTO_INCREMENT COMMENT '收藏编号',
    `user_id`     BIGINT   NOT NULL COMMENT '用户编号',
    `account_id`  BIGINT   NOT NULL COMMENT '账号商品编号',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '收藏时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_favorite_user_account_zlf` (`user_id`, `account_id`),
    KEY `idx_favorite_account_zlf` (`account_id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='账号收藏表 | 项目:game-account-platform-zlf | 作者:zlf | 案例:WEFW-XYES';

-- -----------------------------------------------------------------------------
-- 账号举报表（account_report_zlf）：扩展功能
-- -----------------------------------------------------------------------------
CREATE TABLE `account_report_zlf`
(
    `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '举报编号',
    `account_id`    BIGINT       NOT NULL COMMENT '账号商品编号',
    `reporter_id`   BIGINT       NOT NULL COMMENT '举报人用户编号',
    `report_type`   VARCHAR(30)  NOT NULL COMMENT '举报类型：虚假信息 / 价格欺诈 / 违规账号 / 其他',
    `content`       VARCHAR(500)          DEFAULT NULL COMMENT '举报说明',
    `status`        VARCHAR(20)  NOT NULL DEFAULT 'PENDING' COMMENT '处理状态：PENDING 待处理 / HANDLED 已处理',
    `handle_remark` VARCHAR(200)          DEFAULT NULL COMMENT '处理说明',
    `handled_time`  DATETIME              DEFAULT NULL COMMENT '处理时间',
    `create_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '举报时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_report_user_account_zlf` (`reporter_id`, `account_id`),
    KEY `idx_report_account_zlf` (`account_id`),
    KEY `idx_report_status_zlf` (`status`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='账号举报表 | 项目:game-account-platform-zlf | 作者:zlf | 案例:WEFW-XYES';

-- =============================================================================
-- 初始化数据：游戏分类
-- =============================================================================
INSERT INTO `game_category_zlf` (`id`, `name`, `code`, `description`, `sort`, `status`)
VALUES (1, 'MOBA 竞技', 'MOBA', '多人在线战术竞技类游戏，如王者荣耀、英雄联盟', 1, 1),
       (2, 'FPS 射击', 'FPS', '第一人称射击类游戏，如和平精英、穿越火线', 2, 1),
       (3, '角色扮演', 'RPG', '开放世界与角色扮演类游戏，如原神、崩坏：星穹铁道', 3, 1),
       (4, '卡牌策略', 'CARD', '卡牌与策略类游戏，如炉石传说', 4, 1),
       (5, '竞速体育', 'SPORT', '竞速与体育类游戏，如 FIFA、网易实况', 5, 1);

-- =============================================================================
-- 初始化数据：游戏信息
-- =============================================================================
INSERT INTO `game_info_zlf` (`id`, `category_id`, `name`, `publisher`, `platforms`, `description`, `hot_score`, `status`)
VALUES (1, 1, '王者荣耀', '腾讯游戏', '安卓,iOS', '5V5 英雄公平对战手游，全国热门 MOBA 手游', 98, 1),
       (2, 1, '英雄联盟', '腾讯游戏/拳头', 'PC', '经典 MOBA 端游，拥有大量皮肤与英雄收藏价值', 92, 1),
       (3, 2, '和平精英', '腾讯游戏', '安卓,iOS', '战术竞技射击手游，支持四排开黑', 90, 1),
       (4, 3, '原神', '米哈游', '安卓,iOS,PC', '开放世界冒险 RPG，角色与武器收集为核心', 95, 1),
       (5, 3, '崩坏：星穹铁道', '米哈游', '安卓,iOS,PC', '银河冒险策略 RPG，角色养成体验', 88, 1),
       (6, 2, '穿越火线', '腾讯游戏', 'PC', '经典 FPS 端游，英雄级武器收藏', 78, 1),
       (7, 4, '炉石传说', '暴雪娱乐', 'PC,iOS,安卓', '集换式卡牌对战游戏，卡组与收藏丰富', 70, 1),
       (8, 5, 'FIFA Online 4', '腾讯游戏/EA', 'PC', '足球竞技网游，球员卡与阵容搭建', 65, 1);

-- =============================================================================
-- 初始化数据：账号商品（含卖家自行挂出的外部链接）
-- 状态：1/2/3 在售，4 待审核，5 已售出，6 已下架
-- =============================================================================
INSERT INTO `game_account_zlf` (`id`, `listing_no`, `seller_id`, `game_id`, `category_id`, `server_name`, `platform`,
                                `title`, `description`, `account_level`, `rank_title`, `hero_count`, `skin_count`,
                                `sale_price`, `rent_price`, `deposit`, `trade_type`, `external_link`, `contact_type`,
                                `contact_value`, `tags`, `audit_status`, `audit_remark`, `status`, `locked_order_no`,
                                `rating`, `rating_count`, `view_count`, `favorite_count`, `create_time`)
VALUES (1, 'ZL20260104100100000001', 2, 1, 1, '安卓 QQ 区 201 区', '安卓',
        '王者荣耀 V10 全英雄 208 皮肤 荣耀王者段位', '账号等级 30 级，全英雄 120 个，208 皮肤（含多款限定），当前赛季荣耀王者 50 星，账号已实名，可换绑。',
        30, '荣耀王者 50 星', 120, 208, 2688.00, 58.00, 300.00, 'BOTH',
        'https://www.5173.com/item/ZL-game-king-0001', 'WECHAT', 'zlf_seller_01', 'V10,全英雄,限定皮肤', 'PASS',
        '账号资料齐全，审核通过', 'ON_SALE', NULL, 4.90, 12, 326, 25, '2026-01-04 10:01:00'),
       (2, 'ZL20260104100200000002', 2, 2, 1, '艾欧尼亚', 'PC',
        '英雄联盟 全英雄 156 皮肤 钻石一段位', '全英雄账号，156 皮肤含至臻皮肤，段位钻石一，可改密保，支持分阶段交接。',
        285, '钻石一', 168, 156, 1888.00, 35.00, 200.00, 'SALE',
        'https://www.xianyu.com/item/zlf-lol-0002', 'QQ', '10001', '全英雄,至臻,钻石', 'PASS',
        '资料完整，审核通过', 'ON_SALE', NULL, 4.70, 8, 215, 12, '2026-01-04 10:02:00'),
       (3, 'ZL20260104100300000003', 3, 4, 3, '国服 官服', '安卓',
        '原神 58 金 五星角色 12 个 满级账号', '五星角色 12 个（含雷电将军、纳西妲），五星武器 8 把，冒险等级 60，世界等级 8，仅出租。',
        60, '冒险等级 60', 28, 0, 0.00, 45.00, 500.00, 'RENT',
        'https://www.5173.com/item/ZL-genshin-0003', 'WECHAT', 'zlf_rent_03', '满级,五星角色,出租', 'PASS',
        '出租类账号，审核通过', 'ON_SALE', NULL, 4.80, 5, 178, 9, '2026-01-04 10:03:00'),
       (4, 'ZL20260104100400000004', 3, 3, 2, 'QQ 区', 'iOS',
        '和平精英 皇冠段位 多套载具皮肤', '皇冠段位，多套军需皮肤与载具皮肤，iOS 账号，可出租体验。',
        58, '皇冠 III', 0, 0, 999.00, 25.00, 150.00, 'BOTH',
        'https://www.xianyu.com/item/zlf-pubg-0004', 'QQ', '10002', '皇冠,载具皮肤', 'WAIT',
        NULL, 'WAIT_AUDIT', NULL, 5.00, 0, 0, 0, '2026-01-04 10:04:00'),
       (5, 'ZL20260104100500000005', 2, 5, 3, '国服 官服', 'PC',
        '崩坏：星穹铁道 全限定角色 满命黄泉', '全限定角色，黄泉满命，遗器齐全，已售出（订单 ZG20260106100000000001）。',
        70, '开拓等级 70', 35, 0, 1588.00, 30.00, 0.00, 'SALE',
        'https://www.5173.com/item/ZL-hsr-0005', 'WECHAT', 'zlf_seller_05', '全限定,满命', 'PASS',
        '资料完整，审核通过', 'SOLD', NULL, 5.00, 1, 96, 3, '2026-01-05 09:30:00'),
       (6, 'ZL20260104100600000006', 3, 6, 2, '火线币专区', 'PC',
        '穿越火线 火麒麟+雷神 多英雄级武器', '拥有火麒麟、雷神、黑武士等多把英雄级武器，暂已下架调整价格。',
        120, '元帅', 0, 0, 1299.00, 20.00, 100.00, 'BOTH',
        'https://www.5173.com/item/ZL-cf-0006', 'PHONE', '13800000003', '英雄级,火麒麟', 'PASS',
        '资料完整，审核通过', 'OFFLINE', NULL, 4.60, 3, 64, 2, '2026-01-05 09:40:00');

-- 账号图片
INSERT INTO `game_account_image_zlf` (`account_id`, `image_url`, `sort`)
VALUES (1, 'https://img.zlf-game.com/account/king-0001-1.jpg', 1),
       (1, 'https://img.zlf-game.com/account/king-0001-2.jpg', 2),
       (2, 'https://img.zlf-game.com/account/lol-0002-1.jpg', 1),
       (3, 'https://img.zlf-game.com/account/genshin-0003-1.jpg', 1),
       (4, 'https://img.zlf-game.com/account/pubg-0004-1.jpg', 1),
       (5, 'https://img.zlf-game.com/account/hsr-0005-1.jpg', 1);

-- 收藏数据
INSERT INTO `account_favorite_zlf` (`user_id`, `account_id`, `create_time`)
VALUES (4, 1, '2026-01-05 10:00:00'),
       (4, 3, '2026-01-05 10:05:00'),
       (5, 1, '2026-01-05 11:00:00'),
       (5, 2, '2026-01-05 11:10:00');

-- 举报数据
INSERT INTO `account_report_zlf` (`account_id`, `reporter_id`, `report_type`, `content`, `status`)
VALUES (2, 5, '虚假信息', '商品描述中的皮肤数量与实际截图不一致，请管理员核实。', 'PENDING');
