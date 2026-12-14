package com.zlf.gametrade.gateway.util;

import com.zlf.gametrade.gateway.config.ZlfJwtProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;

/**
 * 网关 JWT 解析支持类（基于 jjwt 0.12.5）。
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * <p>网关负责在转发前对令牌做“验签 + 过期”校验：解析失败时返回 {@code null} 而不抛异常，
 * 由过滤器统一转换为 401 响应；解析成功则由过滤器把用户信息写入下游请求头。</p>
 *
 * @author zlf
 */
@Slf4j
@Component
public class JwtSupport {

    /** 声明：用户 ID（与公共模块 JwtUtils 保持一致） */
    public static final String CLAIM_USER_ID = "userId";

    /** 声明：用户名（与公共模块 JwtUtils 保持一致） */
    public static final String CLAIM_USERNAME = "username";

    /** 声明：昵称（与公共模块 JwtUtils 保持一致） */
    public static final String CLAIM_NICKNAME = "nickname";

    /** 声明：角色（与公共模块 JwtUtils 保持一致） */
    public static final String CLAIM_ROLE = "role";

    /** Bearer 令牌前缀 */
    private static final String BEARER_PREFIX = "Bearer ";

    /** 由配置密钥生成的 HMAC 签名密钥 */
    private final SecretKey secretKey;

    /**
     * 构造器注入 JWT 配置，并依据 secret 生成验签密钥。
     *
     * @param jwtProperties 网关 JWT 配置
     */
    public JwtSupport(ZlfJwtProperties jwtProperties) {
        this.secretKey = Keys.hmacShaKeyFor(jwtProperties.getSecret().getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 解析并校验 JWT（签名与过期时间）。
     *
     * <p>令牌非法、签名不匹配或已过期时返回 {@code null}，不向调用方抛异常。</p>
     *
     * @param token 不含 Bearer 前缀的令牌字符串
     * @return 负载 Claims；解析失败返回 null
     */
    public Claims parse(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        try {
            return Jwts.parser()
                    .verifyWith(secretKey)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (Exception e) {
            // 包括签名错误、格式错误、已过期（ExpiredJwtException）等，统一返回 null
            log.debug("[ZLF-网关] JWT 解析失败：{}", e.getMessage());
            return null;
        }
    }

    /**
     * 从 Authorization 请求头解析令牌（兼容带 "Bearer " 前缀与裸令牌两种写法）。
     *
     * @param authorizationHeader Authorization 请求头原始值
     * @return 令牌字符串；请求头为空或无有效内容时返回 null
     */
    public String resolveToken(String authorizationHeader) {
        if (authorizationHeader == null || authorizationHeader.isBlank()) {
            return null;
        }
        String value = authorizationHeader.trim();
        if (value.regionMatches(true, 0, BEARER_PREFIX, 0, BEARER_PREFIX.length())) {
            value = value.substring(BEARER_PREFIX.length()).trim();
        }
        return value.isEmpty() ? null : value;
    }

    /**
     * 读取 userId 声明并统一转为字符串（JWT 数字反序列化后可能是 Integer 或 Long）。
     *
     * @param claims 令牌负载
     * @return 用户 ID 字符串；不存在时返回 null
     */
    public String resolveUserId(Claims claims) {
        if (claims == null) {
            return null;
        }
        Object userId = claims.get(CLAIM_USER_ID);
        if (userId == null) {
            // 兼容以 sub 存放用户 ID 的令牌（公共模块 JwtUtils 签发时 sub 即为用户 ID）
            userId = claims.getSubject();
        }
        if (userId == null) {
            return null;
        }
        return userId instanceof Number number ? String.valueOf(number.longValue()) : String.valueOf(userId);
    }
}
