package com.zlf.gametrade.common.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * OpenAPI（Swagger）文档配置（zlf / WEFW-XYES）。
 *
 * <p>各微服务共用该配置，通过 zlf.game.api.* 属性区分标题与分组；
 * 支持在 Swagger UI 右上角 Authorize 中填入登录返回的 JWT 令牌。</p>
 *
 * @author zlf
 */
@Configuration
public class OpenApiConfig {

    public static final String SECURITY_SCHEME_NAME = "ZlfBearerAuth";

    private final OpenApiProperties properties;

    public OpenApiConfig(OpenApiProperties properties) {
        this.properties = properties;
    }

    @Bean
    public OpenAPI zlfGameOpenApi() {
        Info info = new Info()
                .title(properties.getTitle())
                .version(properties.getVersion())
                .description(properties.getDescription())
                .contact(new Contact().name("zlf").email("zlf@example.com"))
                .license(new License().name("WEFW-XYES 实训案例扩展 · 作者 zlf"));
        OpenAPI openApi = new OpenAPI()
                .info(info)
                .components(new Components().addSecuritySchemes(SECURITY_SCHEME_NAME,
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("登录接口返回的 token，格式：Bearer {token}")))
                .addSecurityItem(new SecurityRequirement().addList(SECURITY_SCHEME_NAME));
        // serverUrl 留空时由 Springdoc 依据当前请求自动推断，避免各服务 Swagger “Try it out”发往错误端口
        if (properties.getServerUrl() != null && !properties.getServerUrl().isBlank()) {
            openApi.servers(List.of(new Server().url(properties.getServerUrl()).description("本机服务地址（zlf）")));
        }
        return openApi;
    }
}
