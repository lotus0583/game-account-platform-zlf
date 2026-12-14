package com.zlf.gametrade.gateway.filter;

import com.zlf.gametrade.gateway.util.JsonResponseWriter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpMethod;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.function.Function;

/**
 * 内部接口访问拦截过滤器。
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * <p>{@code /internal-zlf/**} 是微服务之间的内部调用接口（需携带 X-Internal-Token），
 * 不应对外暴露。网关直接返回 403 并写出统一 JSON，避免内部接口被浏览器/外部客户端访问。</p>
 *
 * <p>说明：本类同时实现 {@link GlobalFilter}（路由命中后执行，order=-150，
 * 与请求日志、JWT 过滤器构成网关过滤链）与 {@link WebFilter}（未匹配任何路由时的兜底，
 * 避免内部路径落到默认 404 而失去明确的 403 语义）；两处共用 {@link #handle(ServerWebExchange, Function)}
 * 同一判定逻辑，保证行为一致。</p>
 *
 * @author zlf
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class InternalPathBlockFilter implements GlobalFilter, WebFilter, Ordered {

    /** 内部接口统一前缀 */
    public static final String INTERNAL_PATH_PREFIX = "/internal-zlf";

    /** 过滤器顺序：位于请求日志之后、JWT 校验之前 */
    public static final int ORDER = -150;

    private final JsonResponseWriter jsonResponseWriter;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        // 网关全局过滤器分支：路由命中后执行
        return handle(exchange, chain::filter);
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        // WebFilter 兜底分支：请求未匹配任何路由时仍可拦截内部接口
        return handle(exchange, chain::filter);
    }

    /**
     * 内部接口统一判定：命中时写出 403，否则继续执行后续过滤链。
     *
     * @param exchange 当前请求交换对象
     * @param next     后续过滤链执行逻辑
     * @return 响应完成信号
     */
    private Mono<Void> handle(ServerWebExchange exchange, Function<ServerWebExchange, Mono<Void>> next) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getRawPath();
        if (!isInternalPath(path)) {
            return next.apply(exchange);
        }
        HttpMethod httpMethod = request.getMethod();
        log.warn("[ZLF-网关] 拦截内部接口访问：{} {} | traceId={}",
                httpMethod == null ? "UNKNOWN" : httpMethod.name(),
                path,
                request.getHeaders().getFirst(RequestLogGlobalFilter.HEADER_TRACE_ID));
        return jsonResponseWriter.writeForbidden(exchange.getResponse(), "内部接口不允许通过网关访问");
    }

    /**
     * 判断是否为内部接口路径（{@code /internal-zlf} 或 {@code /internal-zlf/...}）。
     *
     * @param path 请求路径
     * @return true 表示内部接口
     */
    private boolean isInternalPath(String path) {
        return path != null
                && (INTERNAL_PATH_PREFIX.equals(path) || path.startsWith(INTERNAL_PATH_PREFIX + "/"));
    }

    @Override
    public int getOrder() {
        return ORDER;
    }
}
