package com.zlf.gametrade.common.util;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 业务编号生成工具（zlf / WEFW-XYES）。
 *
 * <p>单号前缀 ZG（订单）/ ZL（账号挂售），包含 zlf 项目标识。</p>
 *
 * @author zlf
 */
public final class IdUtils {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");

    private IdUtils() {
    }

    /** 生成订单编号，例如 ZG20260101120000123 4567 */
    public static String orderNo() {
        return "ZG" + FORMATTER.format(LocalDateTime.now()) + random4();
    }

    /** 生成账号挂售编号，例如 ZL20260101120000123 4567 */
    public static String listingNo() {
        return "ZL" + FORMATTER.format(LocalDateTime.now()) + random4();
    }

    private static String random4() {
        return String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
    }
}
