package com.zlf.gametrade.common.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * OpenAPI 文档属性（zlf / WEFW-XYES）。
 *
 * @author zlf
 */
@Data
@Component
@ConfigurationProperties(prefix = "zlf.game.api")
public class OpenApiProperties {

    /** 文档标题 */
    private String title = "游戏账号交易平台 API (zlf)";

    /** 分组名称 */
    private String group = "zlf-game-service";

    /** 文档描述 */
    private String description = "基于微服务的游戏账号交易平台接口文档（WEFW-XYES 案例扩展，作者：zlf）";

    /** 版本号 */
    private String version = "v1.0.0";

    /** 服务基础地址说明；留空则使用当前访问地址（Springdoc 自动推断），便于各服务/网关分别调试 */
    private String serverUrl = "";

    /** 作者 */
    private String author = "zlf";
}
