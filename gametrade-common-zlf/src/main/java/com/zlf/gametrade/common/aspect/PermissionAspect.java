package com.zlf.gametrade.common.aspect;

import com.zlf.gametrade.common.auth.RequireAdmin;
import com.zlf.gametrade.common.context.UserContext;
import com.zlf.gametrade.common.exception.BusinessException;
import com.zlf.gametrade.common.result.ResultCode;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * 权限校验切面（zlf / WEFW-XYES）。
 *
 * <p>拦截 {@link RequireAdmin} 注解，校验当前登录用户是否管理员（AOP 应用场景之二）。</p>
 *
 * @author zlf
 */
@Aspect
@Component
@Order(1)
public class PermissionAspect {

    private static final Logger log = LoggerFactory.getLogger(PermissionAspect.class);

    @Before("@annotation(requireAdmin)")
    public void checkAdmin(JoinPoint joinPoint, RequireAdmin requireAdmin) {
        if (!UserContext.isAdmin()) {
            log.warn("[ZLF-权限拦截] 非管理员访问受限操作: {} | 要求: {}",
                    joinPoint.getSignature().toShortString(), requireAdmin.value());
            throw new BusinessException(ResultCode.FORBIDDEN, "该操作仅管理员可执行（" + requireAdmin.value() + "）");
        }
    }
}
