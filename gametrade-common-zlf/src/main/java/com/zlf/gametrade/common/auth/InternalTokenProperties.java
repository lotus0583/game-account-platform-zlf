package com.zlf.gametrade.common.auth;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 内部调用令牌配置（zlf / WEFW-XYES）。
 *
 * <p>商品服务、订单服务之间的内部接口（/internal-zlf/**）不通过网关暴露，
 * 只允许携带内部令牌的服务间调用访问，防止被外部直接调用。</p>
 *
 * @author zlf
 */
@Data
@Component
@ConfigurationProperties(prefix = "zlf.game.internal")
public class InternalTokenProperties {

    /** 内部调用令牌 */
    private String token = "zlf-internal-call-token-2026";

    /** 内部令牌请求头 */
    private String header = "X-Internal-Token";
}
