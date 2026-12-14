package com.zlf.gametrade.product.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 账号收藏实体（对应表 account_favorite_zlf，扩展功能）。
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
@Data
public class AccountFavoriteZlf {

    /** 收藏编号 */
    private Long id;

    /** 用户编号 */
    private Long userId;

    /** 账号商品编号 */
    private Long accountId;

    /** 收藏时间 */
    private LocalDateTime createTime;
}
