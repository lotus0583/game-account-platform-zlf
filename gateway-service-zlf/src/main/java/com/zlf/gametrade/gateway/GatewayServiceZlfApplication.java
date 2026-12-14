package com.zlf.gametrade.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 服务网关启动类。
 *
 * <p>项目：基于微服务的游戏账号交易平台（game-account-platform-zlf）<br>
 * 创建标识：zlf　|　案例编号：WEFW-XYES</p>
 *
 * @author zlf
 */
@SpringBootApplication
public class GatewayServiceZlfApplication {

    public static void main(String[] args) {
        SpringApplication.run(GatewayServiceZlfApplication.class, args);
        System.out.println("[ZLF] gateway-service-zlf 启动成功，端口 8080，统一 Swagger: http://localhost:8080/swagger-ui.html");
    }
}
