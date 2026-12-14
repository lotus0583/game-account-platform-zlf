-- =============================================================================
-- 基于微服务的游戏账号交易平台（游戏账号出售 / 出租）
-- 数据库初始化脚本 00：创建三个逻辑数据库
-- 项目：game-account-platform-zlf    作者/创建标识：zlf
-- 实训案例编号：WEFW-XYES
-- 数据库版本：MySQL 8.x    默认账号：root / root
-- =============================================================================

-- 用户服务数据库
CREATE DATABASE IF NOT EXISTS `game_user_zlf`
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_general_ci;

-- 商品（游戏账号）服务数据库
CREATE DATABASE IF NOT EXISTS `game_product_zlf`
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_general_ci;

-- 订单服务数据库
CREATE DATABASE IF NOT EXISTS `game_order_zlf`
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_general_ci;

-- 说明：三个逻辑库属于同一 MySQL 实例，服务间通过业务编号逻辑关联，不建立跨库外键。
-- 项目创建标识：zlf    案例编号：WEFW-XYES
