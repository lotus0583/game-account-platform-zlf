package com.zlf.gametrade.common.aspect;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 统一操作日志注解（zlf / WEFW-XYES）。
 *
 * <p>标注在 Controller 方法上，由 {@link LogAspect} 通过 AOP 统一记录操作人、参数、耗时与结果，
 * 是实训要求中“至少一个 AOP 应用场景”的实现。</p>
 *
 * @author zlf
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface LogOperation {

    /** 操作说明，例如“发布账号商品” */
    String value();

    /** 是否记录请求参数 */
    boolean recordArgs() default true;
}
