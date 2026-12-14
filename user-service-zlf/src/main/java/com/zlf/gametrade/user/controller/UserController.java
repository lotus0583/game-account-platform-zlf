package com.zlf.gametrade.user.controller;

import com.zlf.gametrade.common.aspect.LogOperation;
import com.zlf.gametrade.common.auth.RequireLogin;
import com.zlf.gametrade.common.result.Result;
import com.zlf.gametrade.user.dto.PasswordUpdateDTO;
import com.zlf.gametrade.user.dto.UserLoginDTO;
import com.zlf.gametrade.user.dto.UserRegisterDTO;
import com.zlf.gametrade.user.dto.UserUpdateDTO;
import com.zlf.gametrade.user.service.UserService;
import com.zlf.gametrade.user.vo.UserLoginVO;
import com.zlf.gametrade.user.vo.UserPublicVO;
import com.zlf.gametrade.user.vo.UserStatusVO;
import com.zlf.gametrade.user.vo.UserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户服务对外接口：注册、登录、登出、本人信息与公开查询。
 *
 * <p>项目：基于微服务的游戏账号交易平台（game-account-platform-zlf）<br>
 * 作者：zlf　|　案例编号：WEFW-XYES</p>
 *
 * <p>Controller 只做参数接收与结果包装，业务逻辑全部在 {@link UserService} 中；
 * 需要登录的接口使用 {@code @RequireLogin}，由公共拦截器校验 JWT。</p>
 *
 * @author zlf
 */
@Tag(name = "01-用户-账号", description = "用户注册、登录、登出、个人信息与密码管理（zlf / WEFW-XYES）")
@RestController
@RequestMapping("/api/users-zlf")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    /**
     * 用户注册。
     *
     * @param dto 注册请求参数
     * @return 注册成功的用户信息
     */
    @Operation(summary = "用户注册",
            description = "用户名唯一、密码 BCrypt 加密存储；注册默认角色 USER、状态启用、信用分 100")
    @LogOperation(value = "用户注册", recordArgs = false)
    @PostMapping("/register")
    public Result<UserVO> register(@Valid @RequestBody UserRegisterDTO dto) {
        return Result.ok("注册成功", userService.register(dto));
    }

    /**
     * 用户登录。
     *
     * @param dto 登录请求参数
     * @return 登录结果（JWT 令牌 + 用户信息）
     */
    @Operation(summary = "用户登录",
            description = "校验用户存在、密码匹配、状态启用；成功后签发 JWT 并记录登录日志（失败也会记录）")
    @LogOperation(value = "用户登录", recordArgs = false)
    @PostMapping("/login")
    public Result<UserLoginVO> login(@Valid @RequestBody UserLoginDTO dto) {
        return Result.ok("登录成功", userService.login(dto));
    }

    /**
     * 退出登录。
     *
     * @return 空结果
     */
    @Operation(summary = "退出登录", description = "JWT 无状态，服务端记录登出日志，客户端丢弃令牌即可")
    @RequireLogin
    @LogOperation("退出登录")
    @PostMapping("/logout")
    public Result<Void> logout() {
        userService.logout();
        return Result.ok();
    }

    /**
     * 查询当前登录用户信息。
     *
     * @return 当前登录用户信息
     */
    @Operation(summary = "查询当前登录用户信息", description = "根据请求头中的 JWT 返回当前用户信息（不含密码）")
    @RequireLogin
    @GetMapping("/me")
    public Result<UserVO> me() {
        return Result.ok(userService.getCurrentUser());
    }

    /**
     * 根据编号查询用户公开信息。
     *
     * @param id 用户编号
     * @return 用户公开信息（不含用户名/手机号/邮箱/密码）
     */
    @Operation(summary = "查询用户公开信息", description = "返回昵称、头像、角色、信用分等公开字段，不含用户名/手机号/邮箱/密码")
    @Parameter(name = "id", description = "用户编号", required = true, example = "2")
    @GetMapping("/{id}")
    public Result<UserPublicVO> getPublicUser(@PathVariable("id") Long id) {
        return Result.ok(userService.getPublicUser(id));
    }

    /**
     * 修改用户信息（本人或管理员）。
     *
     * @param id  目标用户编号
     * @param dto 修改请求参数
     * @return 修改后的用户信息
     */
    @Operation(summary = "修改用户信息", description = "本人或管理员可修改昵称、手机号、邮箱、头像、个人简介")
    @Parameter(name = "id", description = "用户编号", required = true, example = "2")
    @RequireLogin
    @LogOperation("修改用户信息")
    @PutMapping("/{id}")
    public Result<UserVO> updateUser(@PathVariable("id") Long id, @Valid @RequestBody UserUpdateDTO dto) {
        return Result.ok("修改成功", userService.updateUser(id, dto));
    }

    /**
     * 修改当前登录用户密码。
     *
     * @param dto 修改密码请求参数
     * @return 空结果
     */
    @Operation(summary = "修改密码", description = "校验原密码后，将新密码 BCrypt 加密存储")
    @RequireLogin
    @LogOperation(value = "修改密码", recordArgs = false)
    @PutMapping("/password")
    public Result<Void> updatePassword(@Valid @RequestBody PasswordUpdateDTO dto) {
        userService.updatePassword(dto);
        return Result.ok();
    }

    /**
     * 查询用户状态（公开接口）。
     *
     * @param id 用户编号
     * @return 用户状态信息
     */
    @Operation(summary = "查询用户状态", description = "公开接口，返回状态值、状态文本以及是否有效（存在且启用）")
    @Parameter(name = "id", description = "用户编号", required = true, example = "2")
    @GetMapping("/{id}/status")
    public Result<UserStatusVO> getUserStatus(@PathVariable("id") Long id) {
        return Result.ok(userService.getUserStatus(id));
    }
}
