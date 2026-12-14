package com.zlf.gametrade.product.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 游戏信息实体（对应表 game_info_zlf）。
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
@Data
public class GameInfoZlf {

    /** 游戏编号 */
    private Long id;

    /** 分类编号 */
    private Long categoryId;

    /** 游戏名称 */
    private String name;

    /** 发行商 */
    private String publisher;

    /** 支持平台（逗号分隔） */
    private String platforms;

    /** 游戏简介 */
    private String description;

    /** 封面图地址 */
    private String coverUrl;

    /** 热度值 */
    private Integer hotScore;

    /** 状态：1 上架 / 0 下架 */
    private Integer status;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;

    /** 分类名称（关联查询字段，非表字段） */
    private String categoryName;
}
