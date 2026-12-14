package com.zlf.gametrade.gateway.filter;

import com.zlf.gametrade.gateway.config.GameProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import reactor.core.publisher.SignalType;

import java.net.InetSocketAddress;
import java.util.UUID;

/**
 * 全局请求日志与链路标识过滤器。
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * <p>职责（最高优先级，最先执行）：</p>
 * <ol>
 *   <li>生成或透传链路标识 {@code X-Trace-Id}（请求头没有则生成 16 位 UUID）；</li>
 *   <li>向响应头写入实例标识、案例编号、作者与 traceId，便于演示多实例负载均衡与案例溯源；</li>
 *   <li>记录请求方法、路径、客户端地址，并在响应完成后记录 HTTP 状态码与耗时。</li>
 * </ol>
 *
 * @author zlf
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RequestLogGlobalFilter implements GlobalFilter, Ordered {

    /** 链路标识请求/响应头 */
    public static final String HEADER_TRACE_ID = "X-Trace-Id";

    /** 实例标识响应头（多实例负载均衡验证用） */
    public static final String HEADER_INSTANCE = "X-ZLF-Instance";

    /** 案例编号响应头 */
    public static final String HEADER_CASE_CODE = "X-ZLF-Case";

    /** 作者标识响应头 */
    public static final String HEADER_AUTHOR = "X-ZLF-Author";

    /** 过滤器顺序：最高优先级，保证后续过滤器的响应也被记录 */
    public static final int ORDER = -200;

    private final GameProperties gameProperties;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        ServerHttpResponse response = exchange.getResponse();

        // 1. 生成/透传 traceId
        String traceId = resolveTraceId(request);

        // 2. 响应头标识（网关实例、案例编号、作者、链路 ID）
        response.getHeaders().set(HEADER_INSTANCE, gameProperties.getInstance());
        response.getHeaders().set(HEADER_CASE_CODE, gameProperties.getCaseCode());
        response.getHeaders().set(HEADER_AUTHOR, gameProperties.getAuthor());
        response.getHeaders().set(HEADER_TRACE_ID, traceId);

        HttpMethod httpMethod = request.getMethod();
        String method = httpMethod == null ? "UNKNOWN" : httpMethod.name();
        String path = request.getURI().getRawPath();
        String clientIp = resolveClientIp(request);
        log.debug("[ZLF-网关] 收到请求 {} {} | 客户端={} | traceId={}", method, path, clientIp, traceId);

        // 3. 将 traceId 透传给下游微服务（沿用公共模块 X-Trace-Id 约定）
        ServerHttpRequest mutatedRequest = request.mutate()
                .header(HEADER_TRACE_ID, traceId)
                .build();
        ServerWebExchange mutatedExchange = exchange.mutate().request(mutatedRequest).build();

        long start = System.currentTimeMillis();
        return chain.filter(mutatedExchange)
                .doOnError(error -> log.warn("[ZLF-网关] 请求转发异常 {} {} | traceId={} | 原因={}",
                        method, path, traceId, error.getMessage()))
                .doFinally(signal -> {
                    long cost = System.currentTimeMillis() - start;
                    int status = resolveStatus(response, signal);
                    MDC.put("traceId", traceId);
                    try {
                        log.info("[ZLF-网关] {} {} -> {} | {}ms | traceId={} | 客户端={}",
                                method, path, status, cost, traceId, clientIp);
                    } finally {
                        MDC.remove("traceId");
                    }
                });
    }

    /**
     * 解析链路标识：优先透传客户端/上游传入的 X-Trace-Id，否则生成 16 位 UUID。
     *
     * @param request 请求对象
     * @return 链路标识
     */
    private String resolveTraceId(ServerHttpRequest request) {
        String traceId = request.getHeaders().getFirst(HEADER_TRACE_ID);
        if (traceId == null || traceId.isBlank()) {
            return UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        }
        return traceId.trim();
    }

    /**
     * 解析客户端 IP（WebFlux 中通过 remoteAddress 获取，无 Servlet API）。
     *
     * @param request 请求对象
     * @return 客户端地址字符串
     */
    private String resolveClientIp(ServerHttpRequest request) {
        InetSocketAddress remoteAddress = request.getRemoteAddress();
        if (remoteAddress == null || remoteAddress.getAddress() == null) {
            return "unknown";
        }
        return remoteAddress.getAddress().getHostAddress();
    }

    /**
     * 解析最终响应状态码：优先取响应对象上的状态码，缺失时按信号类型兜底。
     *
     * @param response 响应对象
     * @param signal   响应结束信号
     * @return HTTP 状态码数值
     */
    private int resolveStatus(ServerHttpResponse response, SignalType signal) {
        HttpStatusCode statusCode = response.getStatusCode();
        if (statusCode != null) {
            return statusCode.value();
        }
        return signal == SignalType.ON_COMPLETE ? HttpStatus.OK.value() : HttpStatus.INTERNAL_SERVER_ERROR.value();
    }

    @Override
    public int getOrder() {
        return ORDER;
    }
}
