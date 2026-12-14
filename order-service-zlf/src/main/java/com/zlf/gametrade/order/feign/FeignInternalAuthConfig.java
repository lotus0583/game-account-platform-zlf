package com.zlf.gametrade.order.feign;

import com.zlf.gametrade.common.constant.CommonConstants;
import feign.RequestInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Feign 内部调用鉴权配置。
 *
 * <p>项目：game-account-platform-zlf　作者：zlf　案例：WEFW-XYES</p>
 *
 * <p>为所有 Feign 请求统一添加内部调用令牌请求头 {@code X-Internal-Token}
 * 与来源服务标识 {@code X-From-Service}，通过被调用服务的内部接口拦截器校验。</p>
 *
 * @author zlf
 */
@Configuration
public class FeignInternalAuthConfig {

    /** 来源服务标识请求头 */
    private static final String HEADER_FROM_SERVICE = "X-From-Service";

    /** 来源服务名称 */
    private static final String FROM_SERVICE = "order-service-zlf";

    /** 内部调用令牌（来自配置 zlf.game.internal.token） */
    private final String internalToken;

    public FeignInternalAuthConfig(
            @Value("${zlf.game.internal.token:zlf-internal-call-token-2026}") String internalToken) {
        this.internalToken = internalToken;
    }

    /**
     * 内部调用请求拦截器：补充内部令牌与来源服务请求头。
     */
    @Bean
    public RequestInterceptor internalAuthRequestInterceptor() {
        return template -> {
            template.header(CommonConstants.HEADER_INTERNAL_TOKEN, internalToken);
            template.header(HEADER_FROM_SERVICE, FROM_SERVICE);
        };
    }
}
