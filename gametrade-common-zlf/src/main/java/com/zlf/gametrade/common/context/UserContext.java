package com.zlf.gametrade.common.context;

import com.zlf.gametrade.common.constant.CommonConstants;
import com.zlf.gametrade.common.exception.BusinessException;
import com.zlf.gametrade.common.result.ResultCode;

/**
 * 当前登录用户上下文（zlf / WEFW-XYES）。
 *
 * <p>由 {@code AuthInterceptor} 在请求进入时写入、请求结束后清理，业务层通过静态方法获取当前用户。</p>
 *
 * @author zlf
 */
public final class UserContext {

    private static final ThreadLocal<LoginUser> HOLDER = new ThreadLocal<>();

    private UserContext() {
    }

    public static void set(LoginUser loginUser) {
        HOLDER.set(loginUser);
    }

    public static LoginUser get() {
        return HOLDER.get();
    }

    public static void clear() {
        HOLDER.remove();
    }

    /** 获取当前登录用户，未登录抛出 401 */
    public static LoginUser requireLogin() {
        LoginUser user = HOLDER.get();
        if (user == null || user.getUserId() == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        return user;
    }

    /** 获取当前用户编号，未登录抛出 401 */
    public static Long requireUserId() {
        return requireLogin().getUserId();
    }

    /** 获取当前用户编号，未登录返回 null */
    public static Long getUserIdOrNull() {
        LoginUser user = HOLDER.get();
        return user == null ? null : user.getUserId();
    }

    /** 当前用户是否管理员 */
    public static boolean isAdmin() {
        LoginUser user = HOLDER.get();
        return user != null && CommonConstants.ROLE_ADMIN.equalsIgnoreCase(user.getRole());
    }

    /** 要求当前用户为管理员，否则 403 */
    public static void requireAdmin() {
        requireLogin();
        if (!isAdmin()) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
    }

    /** 要求当前用户是资源归属者（本人），否则 403 */
    public static void requireOwner(Long ownerId) {
        Long currentUserId = requireUserId();
        if (ownerId == null || !ownerId.equals(currentUserId)) {
            throw new BusinessException(ResultCode.NOT_ACCOUNT_OWNER);
        }
    }
}
