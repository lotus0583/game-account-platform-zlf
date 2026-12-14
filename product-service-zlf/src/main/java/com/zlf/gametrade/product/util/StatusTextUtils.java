package com.zlf.gametrade.product.util;

import com.zlf.gametrade.common.constant.CommonConstants;

/**
 * 状态 / 交易类型中文文本工具（商品服务）。
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
public final class StatusTextUtils {

    private StatusTextUtils() {
    }

    /**
     * 账号商品状态 -> 中文文本。
     *
     * @param status 状态编码
     * @return 中文文本，未知状态原样返回
     */
    public static String accountStatusText(String status) {
        if (status == null) {
            return null;
        }
        return switch (status) {
            case CommonConstants.ACCOUNT_STATUS_WAIT_AUDIT -> "待审核";
            case CommonConstants.ACCOUNT_STATUS_ON_SALE -> "在售";
            case CommonConstants.ACCOUNT_STATUS_LOCKED -> "已锁定";
            case CommonConstants.ACCOUNT_STATUS_SOLD -> "已售出";
            case CommonConstants.ACCOUNT_STATUS_OFFLINE -> "已下架";
            default -> status;
        };
    }

    /**
     * 审核状态 -> 中文文本。
     *
     * @param auditStatus 审核状态编码
     * @return 中文文本
     */
    public static String auditStatusText(String auditStatus) {
        if (auditStatus == null) {
            return null;
        }
        return switch (auditStatus) {
            case CommonConstants.AUDIT_WAIT -> "待审核";
            case CommonConstants.AUDIT_PASS -> "审核通过";
            case CommonConstants.AUDIT_REJECT -> "审核驳回";
            default -> auditStatus;
        };
    }

    /**
     * 交易类型 -> 中文文本。
     *
     * @param tradeType 交易类型编码
     * @return 中文文本
     */
    public static String tradeTypeText(String tradeType) {
        if (tradeType == null) {
            return null;
        }
        return switch (tradeType) {
            case CommonConstants.TRADE_TYPE_SALE -> "出售";
            case CommonConstants.TRADE_TYPE_RENT -> "出租";
            case CommonConstants.TRADE_TYPE_BOTH -> "出售或出租";
            default -> tradeType;
        };
    }
}
