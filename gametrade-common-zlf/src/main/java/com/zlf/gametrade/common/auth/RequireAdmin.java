package com.zlf.gametrade.common.auth;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 标记接口仅管理员可访问（zlf / WEFW-XYES）。
 *
 * <p>由 {@code PermissionAspect} 通过 AOP 校验，是实训要求的 AOP 应用场景之一。</p>
 *
 * @author zlf
 */
@Documented
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface RequireAdmin {

    /** 说明 */
    String value() default "需要管理员权限";
}
