package com.zlf.gametrade.user.converter;

import com.zlf.gametrade.common.constant.CommonConstants;
import com.zlf.gametrade.user.entity.SysUserZlf;
import com.zlf.gametrade.user.entity.UserLoginLogZlf;
import com.zlf.gametrade.user.vo.LoginLogVO;
import com.zlf.gametrade.user.vo.UserPublicVO;
import com.zlf.gametrade.user.vo.UserStatusVO;
import com.zlf.gametrade.user.vo.UserVO;

/**
 * 用户实体与视图对象转换器。
 *
 * <p>项目：基于微服务的游戏账号交易平台（game-account-platform-zlf）<br>
 * 作者：zlf　|　案例编号：WEFW-XYES</p>
 *
 * <p>统一在此处把实体转换为 VO，保证密码等敏感字段不会泄漏到接口响应中。</p>
 *
 * @author zlf
 */
public final class UserConverter {

    /** 状态文本：启用 */
    public static final String STATUS_TEXT_ENABLED = "启用";

    /** 状态文本：禁用 */
    public static final String STATUS_TEXT_DISABLED = "禁用";

    private UserConverter() {
    }

    /**
     * 实体 -> 用户信息 VO（不含密码）。
     *
     * @param user 用户实体
     * @return 用户信息 VO，入参为 null 时返回 null
     */
    public static UserVO toVO(SysUserZlf user) {
        if (user == null) {
            return null;
        }
        UserVO vo = new UserVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setNickname(user.getNickname());
        vo.setPhone(user.getPhone());
        vo.setEmail(user.getEmail());
        vo.setAvatar(user.getAvatar());
        vo.setRole(user.getRole());
        vo.setStatus(user.getStatus());
        vo.setStatusText(statusText(user.getStatus()));
        vo.setCreditScore(user.getCreditScore());
        vo.setRealNameStatus(user.getRealNameStatus());
        vo.setBio(user.getBio());
        vo.setCreateTime(user.getCreateTime());
        return vo;
    }

    /**
     * 实体 -> 用户公开信息 VO（不含用户名、手机号、邮箱、密码）。
     *
     * @param user 用户实体
     * @return 用户公开信息 VO，入参为 null 时返回 null
     */
    public static UserPublicVO toPublicVO(SysUserZlf user) {
        if (user == null) {
            return null;
        }
        UserPublicVO vo = new UserPublicVO();
        vo.setId(user.getId());
        vo.setNickname(user.getNickname());
        vo.setAvatar(user.getAvatar());
        vo.setRole(user.getRole());
        vo.setStatusText(statusText(user.getStatus()));
        vo.setCreditScore(user.getCreditScore());
        vo.setRealNameStatus(user.getRealNameStatus());
        vo.setBio(user.getBio());
        vo.setCreateTime(user.getCreateTime());
        return vo;
    }

    /**
     * 实体 -> 用户状态 VO。
     *
     * @param user 用户实体
     * @return 用户状态 VO
     */
    public static UserStatusVO toStatusVO(SysUserZlf user) {
        UserStatusVO vo = new UserStatusVO();
        if (user == null) {
            vo.setValid(Boolean.FALSE);
            vo.setStatusText(STATUS_TEXT_DISABLED);
            return vo;
        }
        vo.setUserId(user.getId());
        vo.setStatus(user.getStatus());
        vo.setStatusText(statusText(user.getStatus()));
        vo.setValid(isEnabled(user.getStatus()));
        return vo;
    }

    /**
     * 登录日志实体 -> VO。
     *
     * @param loginLog 登录日志实体
     * @return 登录日志 VO，入参为 null 时返回 null
     */
    public static LoginLogVO toLoginLogVO(UserLoginLogZlf loginLog) {
        if (loginLog == null) {
            return null;
        }
        LoginLogVO vo = new LoginLogVO();
        vo.setId(loginLog.getId());
        vo.setUsername(loginLog.getUsername());
        vo.setLoginIp(loginLog.getLoginIp());
        vo.setUserAgent(loginLog.getUserAgent());
        vo.setSuccess(loginLog.getSuccess());
        vo.setFailReason(loginLog.getFailReason());
        vo.setLoginTime(loginLog.getLoginTime());
        return vo;
    }

    /**
     * 状态码 -> 中文状态文本。
     *
     * @param status 状态：1 启用 / 0 禁用
     * @return 状态文本
     */
    public static String statusText(Integer status) {
        return isEnabled(status) ? STATUS_TEXT_ENABLED : STATUS_TEXT_DISABLED;
    }

    /**
     * 判断用户状态是否为启用。
     *
     * @param status 状态值
     * @return 启用返回 true
     */
    public static boolean isEnabled(Integer status) {
        return status != null && status == CommonConstants.USER_STATUS_ENABLED;
    }
}
