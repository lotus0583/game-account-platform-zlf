package com.zlf.gametrade.gateway.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 网关 JSON 响应写出工具（WebFlux，无 Servlet API）。
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * <p>过滤器在鉴权失败时直接结束请求并写出与各微服务一致的统一响应结构：
 * {@code {"code":401,"message":"...","data":null}}，HTTP 状态码与业务 code 保持一致。</p>
 *
 * @author zlf
 */
@Slf4j
@Component
public class JsonResponseWriter {

    /** 复用 Jackson 序列化器（线程安全，数据仅含 code/message/data） */
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    /**
     * 写出统一错误响应并结束当前请求。
     *
     * @param response   当前响应对象
     * @param httpStatus HTTP 状态码
     * @param code       业务状态码（与 HTTP 状态码保持一致，如 401 / 403）
     * @param message    提示信息
     * @return 响应写出完成信号
     */
    public Mono<Void> writeError(ServerHttpResponse response, HttpStatus httpStatus, int code, String message) {
        response.setStatusCode(httpStatus);
        response.getHeaders().setContentType(new MediaType(MediaType.APPLICATION_JSON, StandardCharsets.UTF_8));
        byte[] bytes;
        try {
            // 使用 LinkedHashMap 保证输出顺序为 code、message、data
            Map<String, Object> body = new LinkedHashMap<>(4);
            body.put("code", code);
            body.put("message", message);
            body.put("data", null);
            bytes = OBJECT_MAPPER.writeValueAsBytes(body);
        } catch (Exception e) {
            // 理论上不会发生，做降级兜底，保证响应体结构仍然合法
            log.warn("[ZLF-网关] 错误响应序列化失败，降级为固定 JSON：{}", e.getMessage());
            bytes = ("{\"code\":" + code + ",\"message\":\"系统繁忙\",\"data\":null}").getBytes(StandardCharsets.UTF_8);
        }
        DataBuffer buffer = response.bufferFactory().wrap(bytes);
        return response.writeWith(Mono.just(buffer));
    }

    /**
     * 写出 401 未登录/令牌失效响应。
     *
     * @param response 当前响应对象
     * @param message  提示信息
     * @return 响应写出完成信号
     */
    public Mono<Void> writeUnauthorized(ServerHttpResponse response, String message) {
        return writeError(response, HttpStatus.UNAUTHORIZED, HttpStatus.UNAUTHORIZED.value(), message);
    }

    /**
     * 写出 403 无权限/禁止访问响应。
     *
     * @param response 当前响应对象
     * @param message  提示信息
     * @return 响应写出完成信号
     */
    public Mono<Void> writeForbidden(ServerHttpResponse response, String message) {
        return writeError(response, HttpStatus.FORBIDDEN, HttpStatus.FORBIDDEN.value(), message);
    }
}
