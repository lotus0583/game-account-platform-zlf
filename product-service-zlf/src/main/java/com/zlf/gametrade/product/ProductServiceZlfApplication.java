package com.zlf.gametrade.product;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * 商品（游戏账号）服务启动类。
 *
 * <p>项目：基于微服务的游戏账号交易平台（game-account-platform-zlf）<br>
 * 创建标识：zlf　|　案例编号：WEFW-XYES</p>
 *
 * @author zlf
 */
@SpringBootApplication(scanBasePackages = "com.zlf.gametrade")
@MapperScan("com.zlf.gametrade.product.mapper")
@EnableFeignClients(basePackages = "com.zlf.gametrade.product.feign")
public class ProductServiceZlfApplication {

    public static void main(String[] args) {
        SpringApplication.run(ProductServiceZlfApplication.class, args);
        System.out.println("[ZLF] product-service-zlf 启动成功，默认端口 8082，Swagger: http://localhost:8082/swagger-ui.html");
    }
}
