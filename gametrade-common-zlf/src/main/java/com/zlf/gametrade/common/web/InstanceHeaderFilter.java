package com.zlf.gametrade.common.web;

import com.zlf.gametrade.common.constant.CommonConstants;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

/**
 * 实例标识与访问日志过滤器（zlf / WEFW-XYES）。
 *
 * <p>为每个响应添加实例标识响应头，用于验证“多实例 + 客户端负载均衡”：
 * 多次请求商品服务时会由 8082 / 8092 不同实例处理，响应头 X-ZLF-Instance 可区分。</p>
 *
 * @author zlf
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class InstanceHeaderFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(InstanceHeaderFilter.class);

    @Value("${spring.application.name:unknown-service}")
    private String applicationName;

    @Value("${server.port:0}")
    private String serverPort;

    @Value("${zlf.game.case-code:WEFW-XYES}")
    private String caseCode;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String traceId = request.getHeader(CommonConstants.HEADER_TRACE_ID);
        if (traceId == null || traceId.isBlank()) {
            traceId = UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        }
        MDC.put("traceId", traceId);
        response.setHeader(CommonConstants.HEADER_TRACE_ID, traceId);
        response.setHeader(CommonConstants.HEADER_INSTANCE, applicationName + ":" + serverPort);
        response.setHeader(CommonConstants.HEADER_CASE_CODE, caseCode);
        response.setHeader("X-ZLF-Author", CommonConstants.PROJECT_AUTHOR);

        long start = System.currentTimeMillis();
        try {
            filterChain.doFilter(request, response);
        } finally {
            long cost = System.currentTimeMillis() - start;
            log.info("[ZLF-访问] {} {} -> {} | 实例={}:{} | 耗时={}ms | traceId={}",
                    request.getMethod(), request.getRequestURI(), response.getStatus(),
                    applicationName, serverPort, cost, traceId);
            MDC.remove("traceId");
        }
    }
}
