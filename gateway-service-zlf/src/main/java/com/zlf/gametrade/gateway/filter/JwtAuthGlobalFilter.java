package com.zlf.gametrade.gateway.filter;

import com.zlf.gametrade.gateway.util.JsonResponseWriter;
import com.zlf.gametrade.gateway.util.JwtSupport;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * 全局 JWT 鉴权过滤器（网关统一安全校验入口）。
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * <p>处理规则：</p>
 * <ol>
 *   <li>请求未携带 Authorization：直接放行，具体业务权限由各微服务自身的
 *       {@code @RequireLogin} / {@code @RequireAdmin} 拦截器校验；</li>
 *   <li>携带 Authorization 但令牌非法/过期：不转发，直接返回 HTTP 401 与统一 JSON
 *       {@code {"code":401,"message":"登录令牌无效或已过期，请重新登录","data":null}}；</li>
 *   <li>令牌合法：解析 claims，向下游请求头写入 {@code X-User-Id}、{@code X-User-Role}、
 *       {@code X-User-Name}，并先删除客户端伪造的同名请求头；</li>
 *   <li>{@code /internal-zlf/**} 由 {@link InternalPathBlockFilter} 提前拦截，不进入本过滤器。</li>
 * </ol>
 *
 * @author zlf
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthGlobalFilter implements GlobalFilter, Ordered {

    /** 当前用户 ID 请求头（网关注入） */
    public static final String HEADER_USER_ID = "X-User-Id";

    /** 当前用户角色请求头（网关注入） */
    public static final String HEADER_USER_ROLE = "X-User-Role";

    /** 当前用户请求头（网关注入） */
    public static final String HEADER_USER_NAME = "X-User-Name";

    /** 过滤器顺序：请求日志（-200）→ 内部接口拦截（-150）→ JWT 校验（-100） */
    public static final int ORDER = -100;

    private final JwtSupport jwtSupport;

    private final JsonResponseWriter jsonResponseWriter;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String authorization = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);

        // 1. 未携带 Authorization：直接放行（公开接口允许匿名访问）
        if (authorization == null || authorization.isBlank()) {
            return chain.filter(exchange);
        }

        // 2. 携带了 Authorization：解析并校验 JWT，非法/过期直接返回 401，不转发
        String token = jwtSupport.resolveToken(authorization);
        Claims claims = token == null ? null : jwtSupport.parse(token);
        if (claims == null) {
            HttpMethod httpMethod = request.getMethod();
            log.warn("[ZLF-网关] JWT 校验未通过，拒绝访问：{} {} | traceId={}",
                    httpMethod == null ? "UNKNOWN" : httpMethod.name(),
                    request.getURI().getRawPath(),
                    request.getHeaders().getFirst(RequestLogGlobalFilter.HEADER_TRACE_ID));
            return jsonResponseWriter.writeUnauthorized(exchange.getResponse(), "登录令牌无效或已过期，请重新登录");
        }

        // 3. 令牌合法：用 claims 重建用户身份请求头，覆盖客户端可能伪造的同名头
        String userId = jwtSupport.resolveUserId(claims);
        String role = claims.get(JwtSupport.CLAIM_ROLE, String.class);
        String username = claims.get(JwtSupport.CLAIM_USERNAME, String.class);
        log.debug("[ZLF-网关] JWT 校验通过：userId={} | username={} | role={} | path={}",
                userId, username, role, request.getURI().getRawPath());

        ServerHttpRequest mutatedRequest = request.mutate()
                .headers(headers -> {
                    // 先删除客户端伪造的同名头，再写入可信的令牌信息
                    headers.remove(HEADER_USER_ID);
                    headers.remove(HEADER_USER_ROLE);
                    headers.remove(HEADER_USER_NAME);
                    if (userId != null && !userId.isBlank()) {
                        headers.set(HEADER_USER_ID, userId);
                    }
                    if (role != null && !role.isBlank()) {
                        headers.set(HEADER_USER_ROLE, role);
                    }
                    if (username != null && !username.isBlank()) {
                        headers.set(HEADER_USER_NAME, username);
                    }
                })
                .build();
        return chain.filter(exchange.mutate().request(mutatedRequest).build());
    }

    @Override
    public int getOrder() {
        return ORDER;
    }
}
