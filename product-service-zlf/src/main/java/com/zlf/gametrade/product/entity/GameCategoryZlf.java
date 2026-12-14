package com.zlf.gametrade.product.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 游戏分类实体（对应表 game_category_zlf）。
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
@Data
public class GameCategoryZlf {

    /** 分类编号 */
    private Long id;

    /** 分类名称 */
    private String name;

    /** 分类编码（唯一） */
    private String code;

    /** 分类描述 */
    private String description;

    /** 分类图标 */
    private String icon;

    /** 排序值（升序） */
    private Integer sort;

    /** 状态：1 启用 / 0 停用 */
    private Integer status;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;
}
