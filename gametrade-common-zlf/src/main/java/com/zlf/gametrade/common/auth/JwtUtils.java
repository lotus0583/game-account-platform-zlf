package com.zlf.gametrade.common.auth;

import com.zlf.gametrade.common.context.LoginUser;
import com.zlf.gametrade.common.exception.BusinessException;
import com.zlf.gametrade.common.result.ResultCode;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * JWT 工具类（zlf / WEFW-XYES）。
 *
 * <p>登录成功后签发令牌，各微服务通过拦截器解析令牌完成身份校验，属于实训要求中的“基本安全校验 / JWT 拓展”。</p>
 *
 * @author zlf
 */
@Component
public class JwtUtils {

    private static final Logger log = LoggerFactory.getLogger(JwtUtils.class);

    public static final String CLAIM_USER_ID = "userId";
    public static final String CLAIM_USERNAME = "username";
    public static final String CLAIM_NICKNAME = "nickname";
    public static final String CLAIM_ROLE = "role";

    private final JwtProperties properties;
    private final SecretKey secretKey;

    public JwtUtils(JwtProperties properties) {
        this.properties = properties;
        this.secretKey = Keys.hmacShaKeyFor(properties.getSecret().getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 签发令牌。
     */
    public String createToken(Long userId, String username, String nickname, String role) {
        Date now = new Date();
        Date expiration = new Date(now.getTime() + properties.getExpireMinutes() * 60_000L);
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .issuer(properties.getIssuer())
                .claim(CLAIM_USER_ID, userId)
                .claim(CLAIM_USERNAME, username)
                .claim(CLAIM_NICKNAME, nickname)
                .claim(CLAIM_ROLE, role)
                .issuedAt(now)
                .expiration(expiration)
                .signWith(secretKey)
                .compact();
    }

    /**
     * 解析令牌，非法或过期抛出 401 业务异常。
     */
    public Claims parseToken(String token) {
        try {
            return Jwts.parser()
                    .verifyWith(secretKey)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (Exception e) {
            log.debug("[ZLF-JWT] 令牌解析失败: {}", e.getMessage());
            throw new BusinessException(ResultCode.UNAUTHORIZED, "登录令牌无效或已过期，请重新登录");
        }
    }

    /**
     * 解析为当前登录用户。
     */
    public LoginUser parseLoginUser(String token) {
        Claims claims = parseToken(token);
        LoginUser loginUser = new LoginUser();
        Object userId = claims.get(CLAIM_USER_ID);
        loginUser.setUserId(userId instanceof Number n ? n.longValue() : Long.valueOf(String.valueOf(userId)));
        loginUser.setUsername(claims.get(CLAIM_USERNAME, String.class));
        loginUser.setNickname(claims.get(CLAIM_NICKNAME, String.class));
        loginUser.setRole(claims.get(CLAIM_ROLE, String.class));
        loginUser.setToken(token);
        return loginUser;
    }

    /**
     * 从 Authorization 请求头提取 token（支持 "Bearer xxx" 与裸 token）。
     */
    public String resolveToken(String authorizationHeader) {
        if (authorizationHeader == null || authorizationHeader.isBlank()) {
            return null;
        }
        String value = authorizationHeader.trim();
        if (value.regionMatches(true, 0, "Bearer ", 0, 7)) {
            value = value.substring(7).trim();
        }
        return value.isEmpty() ? null : value;
    }

    public long getExpireMinutes() {
        return properties.getExpireMinutes();
    }
}
