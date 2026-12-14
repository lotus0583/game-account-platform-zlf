package com.zlf.gametrade.gateway.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 网关聚合接口文档信息配置。
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * <p>聚合文档入口为 {@code http://localhost:8080/swagger-ui.html}，各微服务文档地址已在
 * {@code application.yml} 的 {@code springdoc.swagger-ui.urls} 中配置（/v3/api-docs-user-zlf 等）；
 * 本类只补充网关自身的文档元信息，不改变任何路由结构。</p>
 *
 * @author zlf
 */
@Configuration(proxyBeanMethods = false)
public class GatewayDocConfig {

    /**
     * 网关 OpenAPI 文档元信息。
     *
     * @return OpenAPI 配置对象
     */
    @Bean
    public OpenAPI zlfGatewayOpenApi() {
        return new OpenAPI().info(new Info()
                .title("基于微服务的游戏账号交易平台（zlf）· 服务网关")
                .description("统一入口 http://localhost:8080；聚合用户服务、商品账号服务、订单服务接口文档。"
                        + "实训案例编号：WEFW-XYES，作者：zlf。")
                .version("1.0.0")
                .contact(new Contact().name("zlf")));
    }
}
