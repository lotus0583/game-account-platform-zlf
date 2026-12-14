package com.zlf.gametrade.user.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * 密码编码器配置（BCrypt）。
 *
 * <p>项目：基于微服务的游戏账号交易平台（game-account-platform-zlf）<br>
 * 作者：zlf　|　案例编号：WEFW-XYES</p>
 *
 * <p>密码统一使用 BCrypt 加盐哈希存储（数据库不保存明文），登录时通过 matches 校验。</p>
 *
 * @author zlf
 */
@Configuration
public class PasswordEncoderConfig {

    /**
     * BCrypt 密码编码器（强度 10，与初始化脚本中的演示密码哈希一致）。
     *
     * @return 密码编码器
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
