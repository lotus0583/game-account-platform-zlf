package com.zlf.gametrade.product.service;

import com.zlf.gametrade.common.result.PageResult;
import com.zlf.gametrade.product.vo.AccountListVO;

/**
 * 账号收藏业务接口（商品服务，扩展功能）。
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
public interface FavoriteService {

    /**
     * 收藏商品（登录）。
     *
     * @param accountId 商品编号
     * @return 最新收藏数
     */
    Integer favorite(Long accountId);

    /**
     * 取消收藏（登录）。
     *
     * @param accountId 商品编号
     * @return 最新收藏数
     */
    Integer unfavorite(Long accountId);

    /**
     * 查询我的收藏商品（登录，分页）。
     *
     * @param pageNum  页码
     * @param pageSize 每页条数
     * @return 分页结果
     */
    PageResult<AccountListVO> myFavorites(Integer pageNum, Integer pageSize);
}
