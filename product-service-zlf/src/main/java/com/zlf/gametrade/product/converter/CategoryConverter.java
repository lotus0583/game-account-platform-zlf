package com.zlf.gametrade.product.converter;

import com.zlf.gametrade.product.entity.GameCategoryZlf;
import com.zlf.gametrade.product.vo.CategoryVO;

/**
 * 游戏分类实体 -> VO 转换器（商品服务）。
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
public final class CategoryConverter {

    private CategoryConverter() {
    }

    /**
     * 实体转展示对象。
     *
     * @param entity 分类实体
     * @return 分类 VO，入参为 null 返回 null
     */
    public static CategoryVO toVO(GameCategoryZlf entity) {
        if (entity == null) {
            return null;
        }
        CategoryVO vo = new CategoryVO();
        vo.setId(entity.getId());
        vo.setName(entity.getName());
        vo.setCode(entity.getCode());
        vo.setDescription(entity.getDescription());
        vo.setIcon(entity.getIcon());
        vo.setSort(entity.getSort());
        vo.setStatus(entity.getStatus());
        vo.setStatusText(Integer.valueOf(1).equals(entity.getStatus()) ? "启用" : "停用");
        vo.setCreateTime(entity.getCreateTime());
        return vo;
    }
}
