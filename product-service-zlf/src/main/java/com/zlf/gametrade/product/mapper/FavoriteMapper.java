package com.zlf.gametrade.product.mapper;

import com.zlf.gametrade.product.entity.AccountFavoriteZlf;
import com.zlf.gametrade.product.vo.AccountListVO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 账号收藏 Mapper（account_favorite_zlf，扩展功能）。
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
public interface FavoriteMapper {

    /**
     * 查询用户对某商品的收藏记录。
     *
     * @param userId    用户编号
     * @param accountId 账号商品编号
     * @return 收藏记录，未收藏返回 null
     */
    AccountFavoriteZlf selectByUserAndAccount(@Param("userId") Long userId,
                                              @Param("accountId") Long accountId);

    /**
     * 新增收藏。
     *
     * @param favorite 收藏实体
     * @return 影响行数
     */
    int insert(AccountFavoriteZlf favorite);

    /**
     * 取消收藏。
     *
     * @param userId    用户编号
     * @param accountId 账号商品编号
     * @return 影响行数
     */
    int deleteByUserAndAccount(@Param("userId") Long userId, @Param("accountId") Long accountId);

    /**
     * 分页查询用户收藏的商品（过滤已删除/已下架商品，PageHelper 分页）。
     *
     * @param userId 用户编号
     * @return 商品列表
     */
    List<AccountListVO> selectFavoriteAccounts(@Param("userId") Long userId);
}
