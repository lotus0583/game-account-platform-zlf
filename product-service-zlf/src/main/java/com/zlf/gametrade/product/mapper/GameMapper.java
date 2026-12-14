package com.zlf.gametrade.product.mapper;

import com.zlf.gametrade.product.entity.GameInfoZlf;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 游戏信息 Mapper（game_info_zlf）。
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
public interface GameMapper {

    /**
     * 查询游戏列表（可按分类、关键字、状态过滤，按热度降序）。
     *
     * @param categoryId 分类编号（可空）
     * @param keyword    游戏名称/发行商关键字（可空）
     * @param status     状态：1 上架 / 0 下架（可空表示不过滤）
     * @return 游戏列表（含分类名称）
     */
    List<GameInfoZlf> selectList(@Param("categoryId") Long categoryId,
                                 @Param("keyword") String keyword,
                                 @Param("status") Integer status);

    /**
     * 按主键查询游戏（含分类名称）。
     *
     * @param id 游戏编号
     * @return 游戏实体，不存在返回 null
     */
    GameInfoZlf selectById(@Param("id") Long id);

    /**
     * 新增游戏。
     *
     * @param game 游戏实体
     * @return 影响行数
     */
    int insert(GameInfoZlf game);

    /**
     * 动态修改游戏（仅更新非空字段）。
     *
     * @param game 游戏实体（必须包含 id）
     * @return 影响行数
     */
    int update(GameInfoZlf game);
}
