package com.zlf.gametrade.user.controller;

import com.zlf.gametrade.common.aspect.LogOperation;
import com.zlf.gametrade.common.auth.RequireAdmin;
import com.zlf.gametrade.common.result.PageResult;
import com.zlf.gametrade.common.result.Result;
import com.zlf.gametrade.user.dto.UserStatusDTO;
import com.zlf.gametrade.user.service.UserLoginLogService;
import com.zlf.gametrade.user.service.UserService;
import com.zlf.gametrade.user.vo.LoginLogVO;
import com.zlf.gametrade.user.vo.UserStatisticsVO;
import com.zlf.gametrade.user.vo.UserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户服务管理员接口：用户分页查询、状态管理、统计与登录日志。
 *
 * <p>项目：基于微服务的游戏账号交易平台（game-account-platform-zlf）<br>
 * 作者：zlf　|　案例编号：WEFW-XYES</p>
 *
 * <p>所有方法标注 {@code @RequireAdmin}：先由 JWT 拦截器要求登录，再由权限切面（AOP）校验管理员角色。</p>
 *
 * @author zlf
 */
@Tag(name = "02-用户-管理端", description = "管理员用户管理：分页查询、状态修改、统计、登录日志（zlf / WEFW-XYES）")
@RestController
@RequestMapping("/api/users-zlf")
@RequiredArgsConstructor
public class AdminUserController {

    private final UserService userService;
    private final UserLoginLogService userLoginLogService;

    /**
     * 分页查询用户列表。
     *
     * @param pageNum  页码，默认 1
     * @param pageSize 每页条数，默认 10
     * @param keyword  用户名/昵称/手机号模糊关键字
     * @param role     角色过滤：USER / ADMIN
     * @param status   状态过滤：1 启用 / 0 禁用
     * @return 用户分页结果
     */
    @Operation(summary = "分页查询用户列表",
            description = "支持 keyword（用户名/昵称/手机号模糊）、role、status 过滤，分页由 PageHelper 实现")
    @Parameter(name = "pageNum", description = "页码（从 1 开始）", example = "1")
    @Parameter(name = "pageSize", description = "每页条数（最大 100）", example = "10")
    @Parameter(name = "keyword", description = "关键字：用户名/昵称/手机号模糊匹配", example = "seller")
    @Parameter(name = "role", description = "角色：USER / ADMIN", example = "USER")
    @Parameter(name = "status", description = "状态：1 启用 / 0 禁用", example = "1")
    @RequireAdmin
    @GetMapping
    public Result<PageResult<UserVO>> pageUsers(
            @RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
            @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "role", required = false) String role,
            @RequestParam(value = "status", required = false) Integer status) {
        return Result.ok(userService.pageUsers(pageNum, pageSize, keyword, role, status));
    }

    /**
     * 管理员修改用户状态（启用/禁用）。
     *
     * @param id  目标用户编号
     * @param dto 状态修改请求
     * @return 空结果
     */
    @Operation(summary = "修改用户状态", description = "启用/禁用用户；禁用后用户无法登录，也不能发布商品或下单；不能禁用自己")
    @Parameter(name = "id", description = "用户编号", required = true, example = "4")
    @RequireAdmin
    @LogOperation("修改用户状态")
    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable("id") Long id, @Valid @RequestBody UserStatusDTO dto) {
        userService.updateStatus(id, dto);
        return Result.ok();
    }

    /**
     * 用户统计。
     *
     * @return 用户统计数据
     */
    @Operation(summary = "用户统计",
            description = "统计 totalUsers、enabledUsers、disabledUsers、adminCount、userCount、todayRegistered")
    @RequireAdmin
    @GetMapping("/statistics")
    public Result<UserStatisticsVO> statistics() {
        return Result.ok(userService.getStatistics());
    }

    /**
     * 分页查询用户登录日志。
     *
     * @param id       用户编号
     * @param pageNum  页码，默认 1
     * @param pageSize 每页条数，默认 10
     * @return 登录日志分页结果
     */
    @Operation(summary = "分页查询用户登录日志",
            description = "管理员按用户编号分页查看登录记录（成功与失败均记录，失败含原因）")
    @Parameter(name = "id", description = "用户编号", required = true, example = "2")
    @Parameter(name = "pageNum", description = "页码（从 1 开始）", example = "1")
    @Parameter(name = "pageSize", description = "每页条数（最大 100）", example = "10")
    @RequireAdmin
    @GetMapping("/{id}/login-logs")
    public Result<PageResult<LoginLogVO>> loginLogs(
            @PathVariable("id") Long id,
            @RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
            @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize) {
        return Result.ok(userLoginLogService.pageLoginLogs(id, pageNum, pageSize));
    }
}
