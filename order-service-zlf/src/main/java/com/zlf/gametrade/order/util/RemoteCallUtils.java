package com.zlf.gametrade.order.util;

import com.zlf.gametrade.common.exception.BusinessException;
import com.zlf.gametrade.common.result.Result;
import com.zlf.gametrade.common.result.ResultCode;
import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.Supplier;

/**
 * 跨服务 Feign 调用统一包装工具。
 *
 * <p>项目：game-account-platform-zlf　作者：zlf　案例：WEFW-XYES</p>
 *
 * <p>统一捕获 {@link FeignException} 并转换为业务异常，保证远程故障不会产生“假成功”：</p>
 * <ul>
 *     <li>远程服务返回业务异常状态（HTTP 404/4xx/500 等）→ {@link ResultCode#REMOTE_SERVICE_ERROR}；</li>
 *     <li>远程服务无实例/不可用（HTTP 503、网络异常等）→ {@link ResultCode#REMOTE_SERVICE_UNAVAILABLE}；</li>
 *     <li>远程业务返回失败 → 调用方指定的业务错误码；</li>
 *     <li>非关键调用（信用分、评分同步）使用 {@link #quiet} 只记日志、不影响主流程。</li>
 * </ul>
 *
 * @author zlf
 */
public final class RemoteCallUtils {

    private static final Logger log = LoggerFactory.getLogger(RemoteCallUtils.class);

    private RemoteCallUtils() {
    }

    /**
     * 执行远程调用并返回原始 Result；仅远程通信异常被转换为业务异常。
     *
     * @param action   场景描述（日志用）
     * @param supplier Feign 调用
     * @param failCode 远程失败时使用的业务错误码
     * @param notFoundCode HTTP 404 时使用的业务错误码（可为 null）
     */
    public static <T> Result<T> execute(String action, Supplier<Result<T>> supplier,
                                        ResultCode failCode, ResultCode notFoundCode) {
        try {
            return supplier.get();
        } catch (BusinessException e) {
            throw e;
        } catch (FeignException e) {
            log.error("[ZLF-远程调用异常] 场景={} | HTTP状态={} | 信息={}", action, e.status(), e.getMessage(), e);
            if (notFoundCode != null && e.status() == 404) {
                throw new BusinessException(notFoundCode);
            }
            // 503：负载均衡无可用实例或被调用服务不可用，统一映射为“依赖服务不可用”
            if (e.status() <= 0 || e.status() == 503) {
                throw new BusinessException(ResultCode.REMOTE_SERVICE_UNAVAILABLE,
                        action + "失败：依赖的微服务当前不可用");
            }
            throw new BusinessException(ResultCode.REMOTE_SERVICE_ERROR,
                    action + "失败：远程服务返回异常（HTTP " + e.status() + "）");
        } catch (RuntimeException e) {
            // 负载均衡无可用实例、序列化异常等运行时异常，统一视为远程不可用
            log.error("[ZLF-远程调用异常] 场景={} | 信息={}", action, e.getMessage(), e);
            throw new BusinessException(ResultCode.REMOTE_SERVICE_UNAVAILABLE,
                    action + "失败：依赖的微服务当前不可用");
        }
    }

    /**
     * 执行远程调用并返回原始 Result（404 映射为远程错误，不特殊处理）。
     */
    public static <T> Result<T> execute(String action, Supplier<Result<T>> supplier, ResultCode failCode) {
        return execute(action, supplier, failCode, null);
    }

    /**
     * 执行远程调用并返回业务数据；远程返回失败时抛出调用方指定错误码的业务异常。
     */
    public static <T> T data(String action, Supplier<Result<T>> supplier, ResultCode failCode) {
        return data(action, supplier, failCode, null);
    }

    /**
     * 执行远程调用并返回业务数据（支持 404 映射为“资源不存在”）。
     */
    public static <T> T data(String action, Supplier<Result<T>> supplier,
                             ResultCode failCode, ResultCode notFoundCode) {
        Result<T> result = execute(action, supplier, failCode, notFoundCode);
        if (result == null) {
            log.error("[ZLF-远程调用异常] 场景={} | 远程服务返回空响应", action);
            throw new BusinessException(failCode, action + "失败：远程服务返回空响应");
        }
        if (!result.isSuccess()) {
            log.warn("[ZLF-远程调用失败] 场景={} | 远程错误码={} | 远程提示={}",
                    action, result.getCode(), result.getMessage());
            throw new BusinessException(failCode, action + "失败：" + result.getMessage());
        }
        return result.getData();
    }

    /**
     * 非关键远程调用：失败只记录日志，不影响主流程（如信用分、账号评分同步）。
     */
    public static void quiet(String action, Supplier<? extends Result<?>> supplier) {
        try {
            Result<?> result = supplier.get();
            if (result == null) {
                log.warn("[ZLF-远程调用忽略] 场景={} | 远程服务返回空响应", action);
            } else if (!result.isSuccess()) {
                log.warn("[ZLF-远程调用忽略] 场景={} | 远程错误码={} | 远程提示={}",
                        action, result.getCode(), result.getMessage());
            }
        } catch (Exception e) {
            log.warn("[ZLF-远程调用忽略] 场景={} | 异常={}", action, e.getMessage(), e);
        }
    }
}
