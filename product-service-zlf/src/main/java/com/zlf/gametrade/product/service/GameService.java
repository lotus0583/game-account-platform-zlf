package com.zlf.gametrade.product.service;

import com.zlf.gametrade.product.dto.GameDTO;
import com.zlf.gametrade.product.vo.GameVO;

import java.util.List;

/**
 * 游戏信息业务接口（商品服务）。
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
public interface GameService {

    /**
     * 查询游戏列表（公开；普通用户只能看到上架游戏，管理员可看到全部）。
     *
     * @param categoryId 分类编号（可空）
     * @param keyword    游戏名称/发行商关键字（可空）
     * @return 游戏列表
     */
    List<GameVO> list(Long categoryId, String keyword);

    /**
     * 查询游戏详情（公开）。
     *
     * @param id 游戏编号
     * @return 游戏详情
     */
    GameVO get(Long id);

    /**
     * 新增游戏（管理员）。
     *
     * @param dto 游戏请求
     * @return 新增结果
     */
    GameVO create(GameDTO dto);

    /**
     * 修改游戏（管理员）。
     *
     * @param id  游戏编号
     * @param dto 游戏请求
     * @return 修改结果
     */
    GameVO update(Long id, GameDTO dto);
}
