package com.zlf.gametrade.common.result;

/**
 * 统一错误码（zlf / WEFW-XYES）。
 *
 * <p>业务错误码分段：1xxx 用户、2xxx 商品账号、3xxx 订单、4xxx 远程调用、5xxx 通用。</p>
 *
 * @author zlf
 */
public enum ResultCode {

    /* ------------------------------ 通用 ------------------------------ */
    SUCCESS(200, 200, "操作成功"),
    BAD_REQUEST(400, 400, "请求参数校验失败"),
    UNAUTHORIZED(401, 401, "未登录或登录已过期"),
    FORBIDDEN(403, 403, "无权限执行该操作"),
    NOT_FOUND(404, 404, "请求的资源不存在"),
    METHOD_NOT_ALLOWED(405, 405, "请求方法不支持"),
    CONFLICT(409, 409, "业务状态冲突"),
    INTERNAL_ERROR(500, 500, "系统内部错误"),
    REMOTE_SERVICE_ERROR(502, 502, "远程服务调用失败"),

    /* ------------------------------ 用户 1xxx ------------------------------ */
    USERNAME_EXISTS(1001, 409, "用户名已存在"),
    USER_NOT_FOUND(1002, 404, "用户不存在"),
    LOGIN_FAILED(1003, 401, "用户名或密码错误"),
    USER_DISABLED(1004, 403, "用户已被禁用，无法执行该操作"),
    OLD_PASSWORD_ERROR(1005, 400, "原密码错误"),
    USER_STATUS_ILLEGAL(1006, 409, "用户状态不合法"),
    CANNOT_OPERATE_SELF(1007, 409, "不能对当前登录用户执行该操作"),

    /* ------------------------------ 商品账号 2xxx ------------------------------ */
    ACCOUNT_NOT_FOUND(2001, 404, "游戏账号商品不存在"),
    ACCOUNT_STATUS_ILLEGAL(2002, 409, "账号商品当前状态不允许该操作"),
    NOT_ACCOUNT_OWNER(2003, 403, "只能操作自己发布的账号商品"),
    PRICE_ILLEGAL(2004, 400, "价格必须大于 0"),
    GAME_NOT_FOUND(2005, 404, "游戏不存在"),
    CATEGORY_NOT_FOUND(2006, 404, "游戏分类不存在"),
    ACCOUNT_LOCKED_OR_SOLD(2007, 409, "账号商品已被锁定或售出"),
    GAME_NOT_ON_SALE(2008, 409, "游戏已下架，不能发布该游戏的账号"),
    FAVORITE_EXISTS(2009, 409, "已收藏该账号商品"),
    REPORT_EXISTS(2010, 409, "已举报过该账号商品"),
    EXTERNAL_LINK_ILLEGAL(2011, 400, "外部链接格式不合法（需以 http:// 或 https:// 开头）"),

    /* ------------------------------ 订单 3xxx ------------------------------ */
    ORDER_NOT_FOUND(3001, 404, "订单不存在"),
    CANNOT_BUY_SELF(3002, 409, "不能购买或租赁自己发布的账号"),
    ACCOUNT_NOT_ON_SALE(3003, 409, "账号商品不在售，无法下单"),
    ORDER_STATUS_ILLEGAL(3004, 409, "订单当前状态不允许该操作"),
    ORDER_ALREADY_REVIEWED(3005, 409, "该订单已评价，不能重复评价"),
    ORDER_NOT_OWNER(3006, 403, "无权操作该订单"),
    TRADE_TYPE_NOT_SUPPORT(3007, 409, "该账号不支持所选的交易方式"),
    RENT_DAYS_ILLEGAL(3008, 400, "租赁天数不合法（1~365 天）"),
    BALANCE_NOT_ENOUGH(3009, 409, "模拟支付余额不足"),

    /* ------------------------------ 远程调用 4xxx ------------------------------ */
    REMOTE_USER_VALIDATE_FAIL(4001, 502, "用户服务校验失败，请稍后重试"),
    REMOTE_ACCOUNT_LOCK_FAIL(4002, 502, "商品服务锁定账号失败，请稍后重试"),
    REMOTE_SERVICE_UNAVAILABLE(4003, 503, "依赖的微服务当前不可用");

    /** 业务错误码 */
    private final int code;

    /** HTTP 状态码 */
    private final int httpStatus;

    /** 提示信息 */
    private final String message;

    ResultCode(int code, int httpStatus, String message) {
        this.code = code;
        this.httpStatus = httpStatus;
        this.message = message;
    }

    public int getCode() {
        return code;
    }

    public int getHttpStatus() {
        return httpStatus;
    }

    public String getMessage() {
        return message;
    }
}
