package com.zlf.gametrade.common.auth;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web 拦截器与跨域配置（zlf / WEFW-XYES）。
 *
 * <p>注册内部令牌拦截器（/internal-zlf/**）与 JWT 登录拦截器（/**）。</p>
 *
 * @author zlf
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    private static final String[] SWAGGER_WHITELIST = {
            "/v3/api-docs/**",
            "/swagger-ui/**",
            "/swagger-ui.html",
            "/swagger-resources/**",
            "/webjars/**",
            "/doc.html",
            "/favicon.ico",
            "/error",
            "/actuator/**"
    };

    private final AuthInterceptor authInterceptor;
    private final InternalTokenInterceptor internalTokenInterceptor;

    public WebMvcConfig(AuthInterceptor authInterceptor, InternalTokenInterceptor internalTokenInterceptor) {
        this.authInterceptor = authInterceptor;
        this.internalTokenInterceptor = internalTokenInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 内部接口（服务间调用）令牌校验，优先级最高
        registry.addInterceptor(internalTokenInterceptor)
                .addPathPatterns("/internal-zlf/**")
                .order(0);
        // JWT 登录校验
        registry.addInterceptor(authInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns(SWAGGER_WHITELIST)
                .order(1);
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOriginPatterns("*")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH")
                .allowedHeaders("*")
                .exposedHeaders("X-ZLF-Instance", "X-ZLF-Case", "X-Trace-Id")
                .allowCredentials(true)
                .maxAge(3600);
    }
}
