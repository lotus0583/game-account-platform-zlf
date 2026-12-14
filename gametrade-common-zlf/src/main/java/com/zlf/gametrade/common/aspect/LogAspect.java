package com.zlf.gametrade.common.aspect;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zlf.gametrade.common.context.LoginUser;
import com.zlf.gametrade.common.context.UserContext;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Arrays;

/**
 * 统一日志切面（zlf / WEFW-XYES）。
 *
 * <p>拦截 {@link LogOperation} 注解，记录操作人、操作说明、参数、耗时及异常信息。</p>
 *
 * @author zlf
 */
@Aspect
@Component
@Order(2)
public class LogAspect {

    private static final Logger log = LoggerFactory.getLogger(LogAspect.class);

    private static final int MAX_ARGS_LENGTH = 500;

    private final ObjectMapper objectMapper;

    public LogAspect(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Pointcut("@annotation(com.zlf.gametrade.common.aspect.LogOperation)")
    public void logPointcut() {
        // 切点：标注 @LogOperation 的方法
    }

    @Around(value = "logPointcut() && @annotation(logOperation)")
    public Object around(ProceedingJoinPoint joinPoint, LogOperation logOperation) throws Throwable {
        long start = System.currentTimeMillis();
        LoginUser loginUser = UserContext.get();
        String operator = loginUser == null ? "anonymous"
                : loginUser.getUserId() + "/" + loginUser.getUsername() + "/" + loginUser.getRole();
        String method = joinPoint.getTarget().getClass().getSimpleName() + "." + joinPoint.getSignature().getName();
        String args = logOperation.recordArgs() ? buildArgs(joinPoint.getArgs()) : "-";

        try {
            Object result = joinPoint.proceed();
            long cost = System.currentTimeMillis() - start;
            log.info("[ZLF-操作日志] 操作={} | 操作人={} | 方法={} | 参数={} | 耗时={}ms | 结果=成功",
                    logOperation.value(), operator, method, args, cost);
            return result;
        } catch (Throwable throwable) {
            long cost = System.currentTimeMillis() - start;
            log.warn("[ZLF-操作日志] 操作={} | 操作人={} | 方法={} | 参数={} | 耗时={}ms | 结果=失败: {}",
                    logOperation.value(), operator, method, args, cost, throwable.getMessage());
            throw throwable;
        }
    }

    private String buildArgs(Object[] args) {
        if (args == null || args.length == 0) {
            return "[]";
        }
        try {
            Object[] printable = Arrays.stream(args)
                    .filter(arg -> !(arg instanceof ServletRequest) && !(arg instanceof ServletResponse))
                    .toArray();
            String json = objectMapper.writeValueAsString(printable);
            return json.length() > MAX_ARGS_LENGTH ? json.substring(0, MAX_ARGS_LENGTH) + "..." : json;
        } catch (Exception e) {
            return Arrays.toString(args);
        }
    }
}
