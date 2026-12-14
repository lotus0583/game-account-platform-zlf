package com.zlf.gametrade.product.service;

import com.zlf.gametrade.product.dto.CategoryDTO;
import com.zlf.gametrade.product.vo.CategoryVO;

import java.util.List;

/**
 * 游戏分类业务接口（商品服务）。
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
public interface CategoryService {

    /**
     * 查询全部分类（公开）。
     *
     * @return 分类列表
     */
    List<CategoryVO> list();

    /**
     * 新增分类（管理员）。
     *
     * @param dto 分类请求
     * @return 新增结果
     */
    CategoryVO create(CategoryDTO dto);

    /**
     * 修改分类（管理员）。
     *
     * @param id  分类编号
     * @param dto 分类请求
     * @return 修改结果
     */
    CategoryVO update(Long id, CategoryDTO dto);
}
