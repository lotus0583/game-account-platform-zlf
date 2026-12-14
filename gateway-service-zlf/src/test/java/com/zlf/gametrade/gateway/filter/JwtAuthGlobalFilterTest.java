package com.zlf.gametrade.gateway.filter;

import com.zlf.gametrade.gateway.config.ZlfJwtProperties;
import com.zlf.gametrade.gateway.util.JsonResponseWriter;
import com.zlf.gametrade.gateway.util.JwtSupport;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 网关 JWT 鉴权过滤器单元测试。
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * <p>使用 Mockito 模拟 {@link GatewayFilterChain}，使用 Spring 提供的
 * {@link MockServerHttpRequest} / {@link MockServerWebExchange} 模拟 WebFlux 请求，
 * 不启动 Spring 上下文、不依赖 Nacos 与数据库。覆盖：无令牌放行、非法令牌 401、
 * 过期令牌 401、合法令牌放行并注入 X-User-Id。</p>
 *
 * @author zlf
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("网关 JWT 鉴权过滤器测试（zlf / WEFW-XYES）")
class JwtAuthGlobalFilterTest {

    /** 与 application.yml 中 zlf.game.jwt.secret 保持一致 */
    private static final String SECRET = "zlf-game-account-platform-jwt-secret-key-2026-wefw-xyes";

    /** 与 application.yml 中 zlf.game.jwt.issuer 保持一致 */
    private static final String ISSUER = "zlf-game-account-platform-zlf";

    /** 测试用请求路径（商品服务路由） */
    private static final String TEST_PATH = "/api/accounts-zlf";

    /** 被测过滤器 */
    private JwtAuthGlobalFilter jwtAuthGlobalFilter;

    /** 验签密钥（测试中自行签发合法令牌） */
    private SecretKey secretKey;

    /** Mock 的下游过滤器链 */
    @Mock
    private GatewayFilterChain chain;

    @BeforeEach
    void setUp() {
        ZlfJwtProperties jwtProperties = new ZlfJwtProperties();
        jwtProperties.setSecret(SECRET);
        jwtProperties.setIssuer(ISSUER);
        jwtProperties.setExpireMinutes(120);
        jwtAuthGlobalFilter = new JwtAuthGlobalFilter(new JwtSupport(jwtProperties), new JsonResponseWriter());
        secretKey = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    @DisplayName("无 Authorization 请求头时直接放行（公开接口允许匿名访问）")
    void shouldPassThroughWhenNoAuthorizationHeader() {
        when(chain.filter(any())).thenReturn(Mono.empty());
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get(TEST_PATH).build());

        jwtAuthGlobalFilter.filter(exchange, chain).block();

        ArgumentCaptor<ServerWebExchange> captor = ArgumentCaptor.forClass(ServerWebExchange.class);
        verify(chain).filter(captor.capture());
        assertThat(exchange.getResponse().getStatusCode()).isNotEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(captor.getValue().getRequest().getHeaders().containsKey(
                JwtAuthGlobalFilter.HEADER_USER_ID)).isFalse();
    }

    @Test
    @DisplayName("非法令牌返回 HTTP 401 与统一 JSON，且不向下游转发")
    void shouldReturn401WhenTokenInvalid() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get(TEST_PATH)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer this-is-not-a-valid-jwt")
                        .build());

        jwtAuthGlobalFilter.filter(exchange, chain).block();

        verify(chain, never()).filter(any());
        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(exchange.getResponse().getBodyAsString().block())
                .contains("\"code\":401")
                .contains("登录令牌无效或已过期，请重新登录")
                .contains("\"data\":null");
    }

    @Test
    @DisplayName("已过期令牌返回 HTTP 401，且不向下游转发")
    void shouldReturn401WhenTokenExpired() {
        String expiredToken = createToken(1001L, "zlf-user", "USER", -60_000L);
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get(TEST_PATH)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + expiredToken)
                        .build());

        jwtAuthGlobalFilter.filter(exchange, chain).block();

        verify(chain, never()).filter(any());
        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(exchange.getResponse().getBodyAsString().block()).contains("\"code\":401");
    }

    @Test
    @DisplayName("合法令牌放行，并把 userId/role/username 写入下游请求头")
    void shouldForwardWithUserHeadersWhenTokenValid() {
        String token = createToken(1001L, "zlf-user", "USER", 120_000L);
        AtomicReference<ServerWebExchange> forwardedExchange = new AtomicReference<>();
        when(chain.filter(any())).thenAnswer(invocation -> {
            forwardedExchange.set(invocation.getArgument(0));
            return Mono.<Void>empty();
        });

        // 客户端伪造 X-User-Id / X-User-Role，网关必须用 JWT claims 覆盖
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get(TEST_PATH)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .header(JwtAuthGlobalFilter.HEADER_USER_ID, "9999")
                        .header(JwtAuthGlobalFilter.HEADER_USER_ROLE, "ADMIN")
                        .build());

        jwtAuthGlobalFilter.filter(exchange, chain).block();

        assertThat(exchange.getResponse().getStatusCode()).isNotEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(forwardedExchange.get()).isNotNull();
        ServerHttpRequest forwardedRequest = forwardedExchange.get().getRequest();
        assertThat(forwardedRequest.getHeaders().getFirst(JwtAuthGlobalFilter.HEADER_USER_ID)).isEqualTo("1001");
        assertThat(forwardedRequest.getHeaders().getFirst(JwtAuthGlobalFilter.HEADER_USER_ROLE)).isEqualTo("USER");
        assertThat(forwardedRequest.getHeaders().getFirst(JwtAuthGlobalFilter.HEADER_USER_NAME)).isEqualTo("zlf-user");
    }

    /**
     * 自行签发测试用 JWT（与用户服务 JwtUtils 的 claim 结构保持一致）。
     *
     * @param userId         用户 ID
     * @param username       用户名
     * @param role           角色
     * @param ttlMillisFromNow 相对当前时间的有效期（毫秒，负数表示已过期）
     * @return 紧凑格式的 JWT 字符串
     */
    private String createToken(long userId, String username, String role, long ttlMillisFromNow) {
        Date now = new Date();
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .issuer(ISSUER)
                .claim(JwtSupport.CLAIM_USER_ID, userId)
                .claim(JwtSupport.CLAIM_USERNAME, username)
                .claim(JwtSupport.CLAIM_NICKNAME, "zlf-昵称")
                .claim(JwtSupport.CLAIM_ROLE, role)
                .issuedAt(now)
                .expiration(new Date(now.getTime() + ttlMillisFromNow))
                .signWith(secretKey)
                .compact();
    }
}
