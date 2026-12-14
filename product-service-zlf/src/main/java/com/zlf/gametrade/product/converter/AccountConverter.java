package com.zlf.gametrade.product.converter;

import com.zlf.gametrade.product.entity.GameAccountZlf;
import com.zlf.gametrade.product.vo.AccountVO;

/**
 * 账号商品实体 -> VO 转换器（商品服务）。
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
public final class AccountConverter {

    private AccountConverter() {
    }

    /**
     * 实体转账号商品简要结果（发布/修改返回）。
     *
     * @param account 账号商品实体
     * @return AccountVO，入参为 null 返回 null
     */
    public static AccountVO toAccountVO(GameAccountZlf account) {
        if (account == null) {
            return null;
        }
        AccountVO vo = new AccountVO();
        vo.setId(account.getId());
        vo.setListingNo(account.getListingNo());
        vo.setTitle(account.getTitle());
        vo.setStatus(account.getStatus());
        vo.setAuditStatus(account.getAuditStatus());
        vo.setCreateTime(account.getCreateTime());
        return vo;
    }
}
