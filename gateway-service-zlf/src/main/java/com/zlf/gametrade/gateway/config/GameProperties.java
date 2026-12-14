package com.zlf.gametrade.gateway.config;

import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 网关项目标识配置（响应头标识使用）。
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * <p>读取 {@code zlf.game.case-code}、{@code zlf.game.author}、{@code spring.application.name}、
 * {@code server.port}，用于在网关响应头中写入 {@code X-ZLF-Instance}、{@code X-ZLF-Case}、
 * {@code X-ZLF-Author}，便于演示“多实例负载均衡”与实训案例标识。</p>
 *
 * @author zlf
 */
@Getter
@Component
public class GameProperties {

    /** 实训案例编号（响应头 X-ZLF-Case） */
    private final String caseCode;

    /** 项目作者标识（响应头 X-ZLF-Author） */
    private final String author;

    /** 应用名称（spring.application.name，用于拼装实例标识） */
    private final String applicationName;

    /** 服务端口（server.port，用于拼装实例标识） */
    private final String serverPort;

    /**
     * 构造器注入配置项（避免 @Autowired 字段注入）。
     *
     * @param caseCode        案例编号
     * @param author          作者标识
     * @param applicationName 应用名称
     * @param serverPort      服务端口
     */
    public GameProperties(@Value("${zlf.game.case-code:WEFW-XYES}") String caseCode,
                          @Value("${zlf.game.author:zlf}") String author,
                          @Value("${spring.application.name:gateway-service-zlf}") String applicationName,
                          @Value("${server.port:8080}") String serverPort) {
        this.caseCode = caseCode;
        this.author = author;
        this.applicationName = applicationName;
        this.serverPort = serverPort;
    }

    /**
     * 当前网关实例标识，例如 {@code gateway-service-zlf:8080}。
     *
     * @return 实例标识字符串
     */
    public String getInstance() {
        return applicationName + ":" + serverPort;
    }
}
