package com.zlf.gametrade.common.auth;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * JWT 配置属性（zlf / WEFW-XYES）。
 *
 * @author zlf
 */
@Data
@Component
@ConfigurationProperties(prefix = "zlf.game.jwt")
public class JwtProperties {

    /** 签名密钥（HS256 要求长度不少于 32 字节） */
    private String secret = "zlf-game-account-platform-jwt-secret-key-2026-wefw-xyes";

    /** 过期时间（分钟） */
    private long expireMinutes = 120;

    /** 签发者 */
    private String issuer = "zlf-game-account-platform-zlf";
}
