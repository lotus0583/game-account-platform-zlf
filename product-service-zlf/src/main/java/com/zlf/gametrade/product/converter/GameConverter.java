package com.zlf.gametrade.product.converter;

import com.zlf.gametrade.product.entity.GameInfoZlf;
import com.zlf.gametrade.product.vo.GameVO;

/**
 * 游戏信息实体 -> VO 转换器（商品服务）。
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
public final class GameConverter {

    private GameConverter() {
    }

    /**
     * 实体转展示对象。
     *
     * @param entity 游戏实体
     * @return 游戏 VO，入参为 null 返回 null
     */
    public static GameVO toVO(GameInfoZlf entity) {
        if (entity == null) {
            return null;
        }
        GameVO vo = new GameVO();
        vo.setId(entity.getId());
        vo.setCategoryId(entity.getCategoryId());
        vo.setCategoryName(entity.getCategoryName());
        vo.setName(entity.getName());
        vo.setPublisher(entity.getPublisher());
        vo.setPlatforms(entity.getPlatforms());
        vo.setDescription(entity.getDescription());
        vo.setCoverUrl(entity.getCoverUrl());
        vo.setHotScore(entity.getHotScore());
        vo.setStatus(entity.getStatus());
        vo.setStatusText(Integer.valueOf(1).equals(entity.getStatus()) ? "上架" : "下架");
        vo.setCreateTime(entity.getCreateTime());
        return vo;
    }
}
