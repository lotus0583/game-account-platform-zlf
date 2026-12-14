package com.zlf.gametrade.gateway.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 网关 JWT 配置属性。
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * <p>对应 {@code application.yml} 中的 {@code zlf.game.jwt.*} 配置。网关基于 WebFlux，
 * 不依赖公共模块（公共模块携带 Servlet 栈），因此在此单独声明 JWT 配置并独立解析令牌；
 * 网关只做“校验”，令牌的签发仍由用户服务完成，双方必须使用相同的 secret 与 issuer。</p>
 *
 * @author zlf
 */
@Data
@Component
@ConfigurationProperties(prefix = "zlf.game.jwt")
public class ZlfJwtProperties {

    /** 签名密钥（HS256 要求不少于 32 字节，必须与用户服务签发令牌时使用的密钥一致） */
    private String secret = "zlf-game-account-platform-jwt-secret-key-2026-wefw-xyes";

    /** 令牌过期时间（分钟，仅作配置留存；实际过期校验以令牌自带的 exp 声明为准） */
    private long expireMinutes = 120;

    /** 签发者（必须与用户服务 JwtProperties.issuer 一致） */
    private String issuer = "zlf-game-account-platform-zlf";
}
