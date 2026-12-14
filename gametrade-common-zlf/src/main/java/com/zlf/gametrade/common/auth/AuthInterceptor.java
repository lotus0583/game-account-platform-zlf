package com.zlf.gametrade.common.auth;

import com.zlf.gametrade.common.constant.CommonConstants;
import com.zlf.gametrade.common.context.LoginUser;
import com.zlf.gametrade.common.context.UserContext;
import com.zlf.gametrade.common.exception.BusinessException;
import com.zlf.gametrade.common.result.ResultCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * JWT 登录拦截器（zlf / WEFW-XYES）。
 *
 * <p>解析 Authorization 请求头中的 JWT 并写入 {@link UserContext}；
 * 对标注 {@link RequireLogin} / {@link RequireAdmin} 的接口强制要求登录。</p>
 *
 * @author zlf
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    private final JwtUtils jwtUtils;

    public AuthInterceptor(JwtUtils jwtUtils) {
        this.jwtUtils = jwtUtils;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }

        String token = jwtUtils.resolveToken(request.getHeader(CommonConstants.HEADER_AUTHORIZATION));
        if (token != null) {
            LoginUser loginUser = jwtUtils.parseLoginUser(token);
            UserContext.set(loginUser);
        }

        boolean needLogin = requireLogin(handlerMethod);
        if (needLogin && UserContext.get() == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "请先登录（缺少 Authorization 令牌）");
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        UserContext.clear();
    }

    private boolean requireLogin(HandlerMethod handlerMethod) {
        return AnnotatedElementUtils.hasAnnotation(handlerMethod.getMethod(), RequireLogin.class)
                || AnnotatedElementUtils.hasAnnotation(handlerMethod.getMethod(), RequireAdmin.class)
                || AnnotatedElementUtils.hasAnnotation(handlerMethod.getBeanType(), RequireLogin.class)
                || AnnotatedElementUtils.hasAnnotation(handlerMethod.getBeanType(), RequireAdmin.class);
    }
}
