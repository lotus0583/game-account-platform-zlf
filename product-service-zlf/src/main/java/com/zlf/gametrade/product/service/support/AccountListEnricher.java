package com.zlf.gametrade.product.service.support;

import com.zlf.gametrade.common.api.vo.UserValidateVO;
import com.zlf.gametrade.common.context.LoginUser;
import com.zlf.gametrade.common.context.UserContext;
import com.zlf.gametrade.common.result.Result;
import com.zlf.gametrade.product.entity.GameAccountImageZlf;
import com.zlf.gametrade.product.feign.UserFeignClient;
import com.zlf.gametrade.product.mapper.AccountImageMapper;
import com.zlf.gametrade.product.util.StatusTextUtils;
import com.zlf.gametrade.product.vo.AccountListVO;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 账号商品列表数据补全器（商品服务）。
 *
 * <p>列表 SQL 只返回商品自身与游戏/分类 JOIN 字段，卖家昵称（用户库）与封面图（图片明细表）
 * 由本类在服务层二次补全，避免跨库 JOIN 并减少 N+1 查询。</p>
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
@Component
@RequiredArgsConstructor
public class AccountListEnricher {

    private static final Logger log = LoggerFactory.getLogger(AccountListEnricher.class);

    private final UserFeignClient userFeignClient;
    private final AccountImageMapper accountImageMapper;

    /**
     * 补全列表中的卖家昵称与封面图。
     *
     * @param list 商品列表
     */
    public void enrich(List<AccountListVO> list) {
        if (list == null || list.isEmpty()) {
            return;
        }
        fillStatusText(list);
        fillSellerNames(list);
        fillCoverImages(list);
    }

    /**
     * 补全商品状态中文文本（列表 SQL 只返回状态编码）。
     *
     * @param list 商品列表
     */
    private void fillStatusText(List<AccountListVO> list) {
        for (AccountListVO vo : list) {
            vo.setStatusText(StatusTextUtils.accountStatusText(vo.getStatus()));
        }
    }

    /**
     * 通过用户服务内部接口解析昵称（失败返回 null，不阻断主流程）。
     *
     * @param userId 用户编号
     * @return 昵称或 null
     */
    public String resolveNickname(Long userId) {
        if (userId == null) {
            return null;
        }
        try {
            Result<UserValidateVO> result = userFeignClient.validate(userId);
            if (result != null && result.isSuccess() && result.getData() != null) {
                UserValidateVO data = result.getData();
                if (StringUtils.hasText(data.getNickname())) {
                    return data.getNickname();
                }
                if (StringUtils.hasText(data.getUsername())) {
                    return data.getUsername();
                }
            }
        } catch (Exception e) {
            log.warn("[ZLF-商品服务] 调用用户服务查询昵称失败 userId={} reason={}", userId, e.getMessage());
        }
        return null;
    }

    /**
     * 补全卖家昵称：优先使用当前登录用户昵称（本人商品免远程调用）。
     */
    private void fillSellerNames(List<AccountListVO> list) {
        Map<Long, String> cache = new HashMap<>();
        LoginUser loginUser = UserContext.get();
        if (loginUser != null && loginUser.getUserId() != null && StringUtils.hasText(loginUser.getNickname())) {
            cache.put(loginUser.getUserId(), loginUser.getNickname());
        }
        for (AccountListVO vo : list) {
            if (vo.getSellerId() == null) {
                continue;
            }
            String nickname = cache.get(vo.getSellerId());
            if (nickname == null) {
                nickname = resolveNickname(vo.getSellerId());
                cache.put(vo.getSellerId(), nickname == null ? "" : nickname);
            }
            vo.setSellerName(StringUtils.hasText(nickname) ? nickname : "用户" + vo.getSellerId());
        }
    }

    /**
     * 批量查询图片明细表补全封面图（每页仅一次 SQL）。
     */
    private void fillCoverImages(List<AccountListVO> list) {
        List<Long> accountIds = list.stream()
                .map(AccountListVO::getId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (accountIds.isEmpty()) {
            return;
        }
        Map<Long, String> coverMap = new HashMap<>();
        try {
            List<GameAccountImageZlf> images = accountImageMapper.selectByAccountIds(accountIds);
            if (images != null) {
                for (GameAccountImageZlf image : images) {
                    if (image.getAccountId() != null && StringUtils.hasText(image.getImageUrl())) {
                        coverMap.putIfAbsent(image.getAccountId(), image.getImageUrl());
                    }
                }
            }
        } catch (Exception e) {
            log.warn("[ZLF-商品服务] 查询账号封面图失败 accountIds={} reason={}", accountIds, e.getMessage());
        }
        for (AccountListVO vo : list) {
            if (vo.getCoverImage() == null && vo.getId() != null) {
                vo.setCoverImage(coverMap.get(vo.getId()));
            }
        }
    }
}
