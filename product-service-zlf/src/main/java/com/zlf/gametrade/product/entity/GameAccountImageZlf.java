package com.zlf.gametrade.product.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 账号商品图片实体（对应表 game_account_image_zlf）。
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
@Data
public class GameAccountImageZlf {

    /** 图片编号 */
    private Long id;

    /** 账号商品编号 */
    private Long accountId;

    /** 图片地址 */
    private String imageUrl;

    /** 排序值 */
    private Integer sort;

    /** 创建时间 */
    private LocalDateTime createTime;
}
