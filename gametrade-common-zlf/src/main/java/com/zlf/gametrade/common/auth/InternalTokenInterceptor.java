package com.zlf.gametrade.common.auth;

import com.zlf.gametrade.common.exception.BusinessException;
import com.zlf.gametrade.common.result.ResultCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 内部接口令牌拦截器（zlf / WEFW-XYES）。
 *
 * <p>拦截 /internal-zlf/** 路径，校验服务间调用令牌，外部请求一律拒绝。</p>
 *
 * @author zlf
 */
@Component
public class InternalTokenInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(InternalTokenInterceptor.class);

    private final InternalTokenProperties properties;

    public InternalTokenInterceptor(InternalTokenProperties properties) {
        this.properties = properties;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String token = request.getHeader(properties.getHeader());
        if (token == null || !token.equals(properties.getToken())) {
            log.warn("[ZLF-内部接口拒绝] 非法内部调用 uri={} remote={}", request.getRequestURI(), request.getRemoteAddr());
            throw new BusinessException(ResultCode.FORBIDDEN, "内部接口不允许外部访问（zlf）");
        }
        return true;
    }
}
