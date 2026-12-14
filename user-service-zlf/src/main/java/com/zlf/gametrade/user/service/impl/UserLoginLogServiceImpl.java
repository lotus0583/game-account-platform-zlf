package com.zlf.gametrade.user.service.impl;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.zlf.gametrade.common.result.PageResult;
import com.zlf.gametrade.user.converter.UserConverter;
import com.zlf.gametrade.user.entity.UserLoginLogZlf;
import com.zlf.gametrade.user.mapper.UserLoginLogMapper;
import com.zlf.gametrade.user.service.UserLoginLogService;
import com.zlf.gametrade.user.vo.LoginLogVO;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.List;

/**
 * 用户登录日志服务实现。
 *
 * <p>项目：基于微服务的游戏账号交易平台（game-account-platform-zlf）<br>
 * 作者：zlf　|　案例编号：WEFW-XYES</p>
 *
 * <p>登录成功与失败均写 {@code user_login_log_zlf}；登录 IP 与 User-Agent 从当前请求上下文提取，
 * 写日志失败仅告警，不影响登录主流程。</p>
 *
 * @author zlf
 */
@Service
@RequiredArgsConstructor
public class UserLoginLogServiceImpl implements UserLoginLogService {

    private static final Logger log = LoggerFactory.getLogger(UserLoginLogServiceImpl.class);

    /** 登录 IP 字段最大长度 */
    private static final int LOGIN_IP_MAX_LENGTH = 64;

    /** 用户名字段最大长度 */
    private static final int USERNAME_MAX_LENGTH = 50;

    /** User-Agent 字段最大长度 */
    private static final int USER_AGENT_MAX_LENGTH = 255;

    /** 失败原因字段最大长度 */
    private static final int FAIL_REASON_MAX_LENGTH = 100;

    /** 请求头：代理转发客户端 IP */
    private static final String HEADER_FORWARDED_FOR = "X-Forwarded-For";

    /** 请求头：真实客户端 IP */
    private static final String HEADER_REAL_IP = "X-Real-IP";

    /** 本机 IPv6 回环地址 */
    private static final String IPV6_LOCALHOST = "0:0:0:0:0:0:0:1";

    /** 默认页码 */
    private static final int DEFAULT_PAGE_NUM = 1;

    /** 默认每页条数 */
    private static final int DEFAULT_PAGE_SIZE = 10;

    /** 每页最大条数 */
    private static final int MAX_PAGE_SIZE = 100;

    private final UserLoginLogMapper userLoginLogMapper;

    @Override
    public void recordLoginLog(Long userId, String username, boolean success, String failReason) {
        try {
            UserLoginLogZlf loginLog = new UserLoginLogZlf();
            loginLog.setUserId(userId);
            loginLog.setUsername(truncate(username, USERNAME_MAX_LENGTH));
            loginLog.setLoginIp(truncate(resolveClientIp(), LOGIN_IP_MAX_LENGTH));
            loginLog.setUserAgent(truncate(resolveUserAgent(), USER_AGENT_MAX_LENGTH));
            loginLog.setSuccess(success ? 1 : 0);
            loginLog.setFailReason(truncate(failReason, FAIL_REASON_MAX_LENGTH));
            userLoginLogMapper.insert(loginLog);
        } catch (Exception e) {
            // 登录日志属于审计辅助数据，写入失败不能影响登录主流程
            log.warn("[ZLF-登录日志] 记录登录日志失败，username={} success={} 原因={}", username, success, e.getMessage());
        }
    }

    @Override
    public PageResult<LoginLogVO> pageLoginLogs(Long userId, Integer pageNum, Integer pageSize) {
        int num = (pageNum == null || pageNum < 1) ? DEFAULT_PAGE_NUM : pageNum;
        int size = (pageSize == null || pageSize < 1) ? DEFAULT_PAGE_SIZE : Math.min(pageSize, MAX_PAGE_SIZE);
        PageHelper.startPage(num, size);
        List<UserLoginLogZlf> list = userLoginLogMapper.selectPageByUserId(userId);
        PageInfo<UserLoginLogZlf> pageInfo = new PageInfo<>(list);
        return PageResult.of(pageInfo.getList(), pageInfo.getTotal(), num, size, UserConverter::toLoginLogVO);
    }

    /**
     * 从当前请求上下文解析客户端 IP（优先取代理转发头）。
     *
     * @return 客户端 IP，非 Web 线程返回 null
     */
    private String resolveClientIp() {
        HttpServletRequest request = currentRequest();
        if (request == null) {
            return null;
        }
        String forwardedFor = request.getHeader(HEADER_FORWARDED_FOR);
        if (StringUtils.hasText(forwardedFor)) {
            // 多级代理时第一个地址为真实客户端
            return forwardedFor.split(",")[0].trim();
        }
        String realIp = request.getHeader(HEADER_REAL_IP);
        if (StringUtils.hasText(realIp)) {
            return realIp.trim();
        }
        String remoteAddr = request.getRemoteAddr();
        if (IPV6_LOCALHOST.equals(remoteAddr)) {
            return "127.0.0.1";
        }
        return remoteAddr;
    }

    /**
     * 从当前请求上下文解析 User-Agent。
     *
     * @return User-Agent，非 Web 线程返回 null
     */
    private String resolveUserAgent() {
        HttpServletRequest request = currentRequest();
        return request == null ? null : request.getHeader("User-Agent");
    }

    /**
     * 获取当前线程绑定的 HTTP 请求（单元测试等无请求上下文场景返回 null）。
     *
     * @return 当前请求或 null
     */
    private HttpServletRequest currentRequest() {
        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
        if (attributes instanceof ServletRequestAttributes servletRequestAttributes) {
            return servletRequestAttributes.getRequest();
        }
        return null;
    }

    /**
     * 按数据库字段长度截断字符串。
     *
     * @param value     原始值
     * @param maxLength 最大长度
     * @return 截断后的值
     */
    private String truncate(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }
}
