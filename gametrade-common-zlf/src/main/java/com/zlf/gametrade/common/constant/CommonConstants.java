package com.zlf.gametrade.common.constant;

/**
 * 公共常量（zlf / WEFW-XYES）。
 *
 * @author zlf
 */
public final class CommonConstants {

    private CommonConstants() {
    }

    /* ------------------------------ 项目标识 ------------------------------ */
    /** 项目创建人标识 */
    public static final String PROJECT_AUTHOR = "zlf";

    /** 实训案例编号 */
    public static final String CASE_CODE = "WEFW-XYES";

    /** 项目名称 */
    public static final String PROJECT_NAME = "game-account-platform-zlf";

    /* ------------------------------ 请求头 ------------------------------ */
    /** 认证请求头 */
    public static final String HEADER_AUTHORIZATION = "Authorization";

    /** Bearer 前缀 */
    public static final String TOKEN_PREFIX = "Bearer ";

    /** 内部调用令牌请求头 */
    public static final String HEADER_INTERNAL_TOKEN = "X-Internal-Token";

    /** 当前用户请求头（网关注入） */
    public static final String HEADER_USER_ID = "X-User-Id";
    public static final String HEADER_USER_ROLE = "X-User-Role";
    public static final String HEADER_USER_NAME = "X-User-Name";

    /** 实例标识响应头（负载均衡验证用） */
    public static final String HEADER_INSTANCE = "X-ZLF-Instance";
    public static final String HEADER_CASE_CODE = "X-ZLF-Case";
    public static final String HEADER_TRACE_ID = "X-Trace-Id";

    /* ------------------------------ 角色与状态 ------------------------------ */
    public static final String ROLE_USER = "USER";
    public static final String ROLE_ADMIN = "ADMIN";

    /** 用户状态：启用 */
    public static final int USER_STATUS_ENABLED = 1;
    /** 用户状态：禁用 */
    public static final int USER_STATUS_DISABLED = 0;

    /* ------------------------------ 商品状态 ------------------------------ */
    public static final String ACCOUNT_STATUS_WAIT_AUDIT = "WAIT_AUDIT";
    public static final String ACCOUNT_STATUS_ON_SALE = "ON_SALE";
    public static final String ACCOUNT_STATUS_LOCKED = "LOCKED";
    public static final String ACCOUNT_STATUS_SOLD = "SOLD";
    public static final String ACCOUNT_STATUS_OFFLINE = "OFFLINE";

    /* ------------------------------ 审核状态 ------------------------------ */
    public static final String AUDIT_WAIT = "WAIT";
    public static final String AUDIT_PASS = "PASS";
    public static final String AUDIT_REJECT = "REJECT";

    /* ------------------------------ 交易类型 ------------------------------ */
    public static final String TRADE_TYPE_SALE = "SALE";
    public static final String TRADE_TYPE_RENT = "RENT";
    public static final String TRADE_TYPE_BOTH = "BOTH";

    /* ------------------------------ 订单状态 ------------------------------ */
    public static final String ORDER_STATUS_PENDING_PAYMENT = "PENDING_PAYMENT";
    public static final String ORDER_STATUS_PAID = "PAID";
    public static final String ORDER_STATUS_COMPLETED = "COMPLETED";
    public static final String ORDER_STATUS_CANCELLED = "CANCELLED";

    /* ------------------------------ 通知 ------------------------------ */
    public static final int NOTIFICATION_UNREAD = 0;
    public static final int NOTIFICATION_READ = 1;
}
