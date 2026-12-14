package com.zlf.gametrade.order;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * 订单服务启动类。
 *
 * <p>项目：基于微服务的游戏账号交易平台（game-account-platform-zlf）<br>
 * 创建标识：zlf　|　案例编号：WEFW-XYES</p>
 *
 * @author zlf
 */
@SpringBootApplication(scanBasePackages = "com.zlf.gametrade")
@MapperScan("com.zlf.gametrade.order.mapper")
@EnableFeignClients(basePackages = "com.zlf.gametrade.order.feign")
public class OrderServiceZlfApplication {

    public static void main(String[] args) {
        SpringApplication.run(OrderServiceZlfApplication.class, args);
        System.out.println("[ZLF] order-service-zlf 启动成功，端口 8083，Swagger: http://localhost:8083/swagger-ui.html");
    }
}
