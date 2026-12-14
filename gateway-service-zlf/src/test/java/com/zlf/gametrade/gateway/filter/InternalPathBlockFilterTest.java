package com.zlf.gametrade.gateway.filter;

import com.zlf.gametrade.gateway.util.JsonResponseWriter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 内部接口拦截过滤器单元测试。
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * <p>验证 {@code /internal-zlf/**} 在网关过滤链（GlobalFilter）与 WebFilter 兜底分支
 * 均返回 HTTP 403 + 统一 JSON，且请求不会继续向下游转发；普通业务路径正常放行。</p>
 *
 * @author zlf
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("内部接口拦截过滤器测试（zlf / WEFW-XYES）")
class InternalPathBlockFilterTest {

    /** 被测过滤器 */
    private InternalPathBlockFilter internalPathBlockFilter;

    /** Mock 的网关过滤器链 */
    @Mock
    private GatewayFilterChain gatewayFilterChain;

    /** Mock 的 WebFilter 链（未匹配路由时的兜底场景） */
    @Mock
    private WebFilterChain webFilterChain;

    @BeforeEach
    void setUp() {
        internalPathBlockFilter = new InternalPathBlockFilter(new JsonResponseWriter());
    }

    @Test
    @DisplayName("GlobalFilter：/internal-zlf/** 返回 403 且不向下游转发")
    void shouldBlockInternalPathInGatewayChain() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/internal-zlf/users/1/validate").build());

        internalPathBlockFilter.filter(exchange, gatewayFilterChain).block();

        verify(gatewayFilterChain, never()).filter(any());
        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(exchange.getResponse().getBodyAsString().block())
                .contains("\"code\":403")
                .contains("内部接口不允许通过网关访问")
                .contains("\"data\":null");
    }

    @Test
    @DisplayName("WebFilter 兜底：未匹配路由的内部路径同样返回 403")
    void shouldBlockInternalPathInWebFilterChain() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/internal-zlf/accounts/8").build());

        internalPathBlockFilter.filter(exchange, webFilterChain).block();

        verify(webFilterChain, never()).filter(any());
        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("内部接口前缀本身（/internal-zlf）也被拦截")
    void shouldBlockInternalPrefixExactPath() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/internal-zlf").build());

        internalPathBlockFilter.filter(exchange, webFilterChain).block();

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("普通业务路径正常放行，不返回 403")
    void shouldPassThroughNormalBusinessPath() {
        when(gatewayFilterChain.filter(any())).thenReturn(Mono.empty());
        when(webFilterChain.filter(any())).thenReturn(Mono.empty());
        MockServerWebExchange gatewayExchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/accounts-zlf").build());
        MockServerWebExchange webExchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/accounts-zlf").build());

        internalPathBlockFilter.filter(gatewayExchange, gatewayFilterChain).block();
        internalPathBlockFilter.filter(webExchange, webFilterChain).block();

        verify(gatewayFilterChain).filter(gatewayExchange);
        verify(webFilterChain).filter(webExchange);
        assertThat(gatewayExchange.getResponse().getStatusCode()).isNotEqualTo(HttpStatus.FORBIDDEN);
        assertThat(webExchange.getResponse().getStatusCode()).isNotEqualTo(HttpStatus.FORBIDDEN);
    }
}
