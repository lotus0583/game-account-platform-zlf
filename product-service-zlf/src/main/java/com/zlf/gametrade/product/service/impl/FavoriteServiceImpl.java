package com.zlf.gametrade.product.service.impl;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.zlf.gametrade.common.context.UserContext;
import com.zlf.gametrade.common.exception.BusinessException;
import com.zlf.gametrade.common.result.PageResult;
import com.zlf.gametrade.common.result.ResultCode;
import com.zlf.gametrade.product.entity.AccountFavoriteZlf;
import com.zlf.gametrade.product.entity.GameAccountZlf;
import com.zlf.gametrade.product.mapper.AccountMapper;
import com.zlf.gametrade.product.mapper.FavoriteMapper;
import com.zlf.gametrade.product.service.FavoriteService;
import com.zlf.gametrade.product.service.support.AccountListEnricher;
import com.zlf.gametrade.product.vo.AccountListVO;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Function;

/**
 * 账号收藏业务实现（商品服务，扩展功能）。
 *
 * <p>收藏成功 favorite_count +1，取消收藏 -1（不会小于 0），并返回最新收藏数。</p>
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
@Service
@RequiredArgsConstructor
public class FavoriteServiceImpl implements FavoriteService {

    private static final Logger log = LoggerFactory.getLogger(FavoriteServiceImpl.class);

    private static final int DEFAULT_PAGE_SIZE = 10;

    private static final int MAX_PAGE_SIZE = 100;

    private final FavoriteMapper favoriteMapper;
    private final AccountMapper accountMapper;
    private final AccountListEnricher accountListEnricher;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Integer favorite(Long accountId) {
        Long userId = UserContext.requireUserId();
        requireAccount(accountId);
        if (favoriteMapper.selectByUserAndAccount(userId, accountId) != null) {
            throw new BusinessException(ResultCode.FAVORITE_EXISTS);
        }
        try {
            AccountFavoriteZlf favorite = new AccountFavoriteZlf();
            favorite.setUserId(userId);
            favorite.setAccountId(accountId);
            favorite.setCreateTime(LocalDateTime.now());
            favoriteMapper.insert(favorite);
        } catch (DuplicateKeyException e) {
            // 并发重复收藏：唯一索引兜底
            throw new BusinessException(ResultCode.FAVORITE_EXISTS);
        }
        accountMapper.incrementFavoriteCount(accountId, 1);
        log.info("[ZLF-商品服务] 收藏商品成功 userId={} accountId={}", userId, accountId);
        return latestFavoriteCount(accountId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Integer unfavorite(Long accountId) {
        Long userId = UserContext.requireUserId();
        requireAccount(accountId);
        if (favoriteMapper.selectByUserAndAccount(userId, accountId) != null) {
            favoriteMapper.deleteByUserAndAccount(userId, accountId);
            accountMapper.incrementFavoriteCount(accountId, -1);
            log.info("[ZLF-商品服务] 取消收藏商品 userId={} accountId={}", userId, accountId);
        }
        return latestFavoriteCount(accountId);
    }

    @Override
    public PageResult<AccountListVO> myFavorites(Integer pageNum, Integer pageSize) {
        Long userId = UserContext.requireUserId();
        int num = (pageNum == null || pageNum < 1) ? 1 : pageNum;
        int size = (pageSize == null || pageSize < 1) ? DEFAULT_PAGE_SIZE : Math.min(pageSize, MAX_PAGE_SIZE);
        PageHelper.startPage(num, size);
        List<AccountListVO> list = favoriteMapper.selectFavoriteAccounts(userId);
        PageInfo<AccountListVO> pageInfo = new PageInfo<>(list);
        accountListEnricher.enrich(list);
        return PageResult.of(list, pageInfo.getTotal(), num, size, Function.identity());
    }

    /**
     * 校验商品存在且未删除。
     */
    private void requireAccount(Long accountId) {
        GameAccountZlf account = accountMapper.selectById(accountId);
        if (account == null) {
            throw new BusinessException(ResultCode.ACCOUNT_NOT_FOUND);
        }
    }

    /**
     * 查询数据库中的最新收藏数。
     */
    private Integer latestFavoriteCount(Long accountId) {
        Integer count = accountMapper.selectFavoriteCount(accountId);
        return count == null ? 0 : count;
    }
}
