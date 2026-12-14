package com.zlf.gametrade.product.mapper;

import com.zlf.gametrade.product.entity.GameAccountImageZlf;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 账号商品图片 Mapper（game_account_image_zlf）。
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
public interface AccountImageMapper {

    /**
     * 批量写入账号图片。
     *
     * @param accountId 账号商品编号
     * @param images    图片地址列表
     * @return 影响行数
     */
    int batchInsert(@Param("accountId") Long accountId, @Param("images") List<String> images);

    /**
     * 查询账号图片地址（按排序值升序）。
     *
     * @param accountId 账号商品编号
     * @return 图片地址列表
     */
    List<String> selectUrlsByAccountId(@Param("accountId") Long accountId);

    /**
     * 批量查询多个账号的图片（列表页补全封面图使用）。
     *
     * @param accountIds 账号商品编号列表
     * @return 图片明细（按账号、排序值升序）
     */
    List<GameAccountImageZlf> selectByAccountIds(@Param("accountIds") List<Long> accountIds);

    /**
     * 删除账号全部图片（修改商品时覆盖旧图）。
     *
     * @param accountId 账号商品编号
     * @return 影响行数
     */
    int deleteByAccountId(@Param("accountId") Long accountId);
}
