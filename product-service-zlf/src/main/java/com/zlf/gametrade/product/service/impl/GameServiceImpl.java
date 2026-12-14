package com.zlf.gametrade.product.service.impl;

import com.zlf.gametrade.common.context.UserContext;
import com.zlf.gametrade.common.exception.BusinessException;
import com.zlf.gametrade.common.result.ResultCode;
import com.zlf.gametrade.product.converter.GameConverter;
import com.zlf.gametrade.product.dto.GameDTO;
import com.zlf.gametrade.product.entity.GameCategoryZlf;
import com.zlf.gametrade.product.entity.GameInfoZlf;
import com.zlf.gametrade.product.mapper.CategoryMapper;
import com.zlf.gametrade.product.mapper.GameMapper;
import com.zlf.gametrade.product.service.GameService;
import com.zlf.gametrade.product.vo.GameVO;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 游戏信息业务实现（商品服务）。
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
@Service
@RequiredArgsConstructor
public class GameServiceImpl implements GameService {

    private static final Logger log = LoggerFactory.getLogger(GameServiceImpl.class);

    private final GameMapper gameMapper;
    private final CategoryMapper categoryMapper;

    @Override
    public List<GameVO> list(Long categoryId, String keyword) {
        // 公开列表只展示上架游戏；管理员可查询全部
        Integer status = UserContext.isAdmin() ? null : 1;
        String kw = StringUtils.hasText(keyword) ? keyword.trim() : null;
        return gameMapper.selectList(categoryId, kw, status).stream().map(GameConverter::toVO).toList();
    }

    @Override
    public GameVO get(Long id) {
        GameInfoZlf game = gameMapper.selectById(id);
        if (game == null) {
            throw new BusinessException(ResultCode.GAME_NOT_FOUND);
        }
        return GameConverter.toVO(game);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public GameVO create(GameDTO dto) {
        UserContext.requireAdmin();
        requireCategory(dto.getCategoryId());
        LocalDateTime now = LocalDateTime.now();
        GameInfoZlf game = new GameInfoZlf();
        game.setCategoryId(dto.getCategoryId());
        game.setName(dto.getName().trim());
        game.setPublisher(dto.getPublisher());
        game.setPlatforms(dto.getPlatforms());
        game.setDescription(dto.getDescription());
        game.setCoverUrl(dto.getCoverUrl());
        game.setHotScore(dto.getHotScore() == null ? 0 : dto.getHotScore());
        game.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        game.setCreateTime(now);
        game.setUpdateTime(now);
        gameMapper.insert(game);
        log.info("[ZLF-商品服务] 新增游戏 id={} name={}", game.getId(), game.getName());
        return GameConverter.toVO(gameMapper.selectById(game.getId()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public GameVO update(Long id, GameDTO dto) {
        UserContext.requireAdmin();
        GameInfoZlf exist = gameMapper.selectById(id);
        if (exist == null) {
            throw new BusinessException(ResultCode.GAME_NOT_FOUND);
        }
        if (dto.getCategoryId() != null) {
            requireCategory(dto.getCategoryId());
        }
        GameInfoZlf update = new GameInfoZlf();
        update.setId(id);
        update.setCategoryId(dto.getCategoryId());
        update.setName(dto.getName());
        update.setPublisher(dto.getPublisher());
        update.setPlatforms(dto.getPlatforms());
        update.setDescription(dto.getDescription());
        update.setCoverUrl(dto.getCoverUrl());
        update.setHotScore(dto.getHotScore());
        update.setStatus(dto.getStatus());
        gameMapper.update(update);
        log.info("[ZLF-商品服务] 修改游戏 id={}", id);
        return GameConverter.toVO(gameMapper.selectById(id));
    }

    /**
     * 校验分类是否存在。
     *
     * @param categoryId 分类编号
     */
    private void requireCategory(Long categoryId) {
        if (categoryId == null) {
            throw new BusinessException(ResultCode.CATEGORY_NOT_FOUND);
        }
        GameCategoryZlf category = categoryMapper.selectById(categoryId);
        if (category == null) {
            throw new BusinessException(ResultCode.CATEGORY_NOT_FOUND);
        }
    }
}
