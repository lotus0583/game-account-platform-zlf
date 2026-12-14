package com.zlf.gametrade.product.feign;

import com.zlf.gametrade.common.auth.InternalTokenProperties;
import feign.RequestInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Feign 内部调用认证配置（商品服务）。
 *
 * <p>为服务间内部接口调用自动添加 {@code X-Internal-Token} 请求头，令牌值来自配置
 * {@code zlf.game.internal.token}（通过公共模块 InternalTokenProperties 注入）。</p>
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
@Configuration(proxyBeanMethods = false)
public class FeignInternalAuthConfig {

    /**
     * 内部令牌请求拦截器。
     *
     * @param internalTokenProperties 内部令牌配置
     * @return Feign 请求拦截器
     */
    @Bean
    public RequestInterceptor internalTokenRequestInterceptor(InternalTokenProperties internalTokenProperties) {
        return template -> {
            String token = internalTokenProperties.getToken();
            String header = internalTokenProperties.getHeader();
            if (token != null && !token.isBlank() && header != null && !header.isBlank()) {
                template.header(header, token);
            }
        };
    }
}
