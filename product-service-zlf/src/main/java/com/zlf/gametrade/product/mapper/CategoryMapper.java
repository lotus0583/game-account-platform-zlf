package com.zlf.gametrade.product.mapper;

import com.zlf.gametrade.product.entity.GameCategoryZlf;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 游戏分类 Mapper（game_category_zlf）。
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
public interface CategoryMapper {

    /**
     * 查询全部分类（按排序值升序）。
     *
     * @return 分类列表
     */
    List<GameCategoryZlf> selectList();

    /**
     * 按主键查询分类。
     *
     * @param id 分类编号
     * @return 分类实体，不存在返回 null
     */
    GameCategoryZlf selectById(@Param("id") Long id);

    /**
     * 按编码查询分类（用于唯一性校验）。
     *
     * @param code 分类编码
     * @return 分类实体，不存在返回 null
     */
    GameCategoryZlf selectByCode(@Param("code") String code);

    /**
     * 新增分类。
     *
     * @param category 分类实体
     * @return 影响行数
     */
    int insert(GameCategoryZlf category);

    /**
     * 动态修改分类（仅更新非空字段）。
     *
     * @param category 分类实体（必须包含 id）
     * @return 影响行数
     */
    int update(GameCategoryZlf category);
}
