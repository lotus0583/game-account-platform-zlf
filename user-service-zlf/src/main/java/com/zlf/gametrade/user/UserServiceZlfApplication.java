package com.zlf.gametrade.user;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 用户服务启动类。
 *
 * <p>项目：基于微服务的游戏账号交易平台（game-account-platform-zlf）<br>
 * 创建标识：zlf　|　案例编号：WEFW-XYES</p>
 *
 * @author zlf
 */
@SpringBootApplication(scanBasePackages = "com.zlf.gametrade")
@MapperScan("com.zlf.gametrade.user.mapper")
public class UserServiceZlfApplication {

    public static void main(String[] args) {
        SpringApplication.run(UserServiceZlfApplication.class, args);
        System.out.println("[ZLF] user-service-zlf 启动成功，端口 8081，Swagger: http://localhost:8081/swagger-ui.html");
    }
}
