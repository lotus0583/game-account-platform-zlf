package com.zlf.gametrade.user.service;

import com.zlf.gametrade.common.result.PageResult;
import com.zlf.gametrade.user.vo.LoginLogVO;

/**
 * 用户登录日志服务接口。
 *
 * <p>项目：基于微服务的游戏账号交易平台（game-account-platform-zlf）<br>
 * 作者：zlf　|　案例编号：WEFW-XYES</p>
 *
 * <p>登录成功与失败（用户不存在、密码错误、账号禁用）均写库，形成安全审计记录；
 * 日志写入失败不影响登录主流程。</p>
 *
 * @author zlf
 */
public interface UserLoginLogService {

    /**
     * 记录一次登录尝试（成功或失败）。
     *
     * @param userId     用户编号（用户不存在时为 null）
     * @param username   登录用户名
     * @param success    是否成功
     * @param failReason 失败原因（成功时可为 null）
     */
    void recordLoginLog(Long userId, String username, boolean success, String failReason);

    /**
     * 管理员分页查询指定用户的登录日志。
     *
     * @param userId   用户编号
     * @param pageNum  页码
     * @param pageSize 每页条数
     * @return 登录日志分页结果
     */
    PageResult<LoginLogVO> pageLoginLogs(Long userId, Integer pageNum, Integer pageSize);
}
