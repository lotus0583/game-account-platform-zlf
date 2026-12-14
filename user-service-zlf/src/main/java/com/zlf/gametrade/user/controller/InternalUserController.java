package com.zlf.gametrade.user.controller;

import com.zlf.gametrade.common.api.dto.CreditAdjustDTO;
import com.zlf.gametrade.common.api.vo.UserValidateVO;
import com.zlf.gametrade.common.aspect.LogOperation;
import com.zlf.gametrade.common.result.Result;
import com.zlf.gametrade.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户服务内部接口：供商品服务、订单服务通过 Feign 调用。
 *
 * <p>项目：基于微服务的游戏账号交易平台（game-account-platform-zlf）<br>
 * 作者：zlf　|　案例编号：WEFW-XYES</p>
 *
 * <p>路径统一以 {@code /internal-zlf/} 开头，公共模块的 {@code InternalTokenInterceptor}
 * 要求请求头携带 {@code X-Internal-Token}，外部请求一律 403。</p>
 *
 * @author zlf
 */
@Tag(name = "03-用户-内部接口", description = "服务间调用：用户有效性校验、信用分调整（需 X-Internal-Token 请求头）")
@RestController
@RequestMapping("/internal-zlf/users")
@RequiredArgsConstructor
public class InternalUserController {

    private final UserService userService;

    /**
     * 校验用户有效性（存在且状态为启用）。
     *
     * @param id 用户编号
     * @return 校验结果，用户不存在或已禁用时 valid=false
     */
    @Operation(summary = "校验用户有效性",
            description = "商品服务发布商品、订单服务下单前调用；返回 valid=true 表示用户存在且状态为启用")
    @Parameter(name = "id", description = "用户编号", required = true, example = "2")
    @LogOperation("内部接口-校验用户有效性")
    @GetMapping("/{id}/validate")
    public Result<UserValidateVO> validate(@PathVariable("id") Long id) {
        return Result.ok(userService.validateUser(id));
    }

    /**
     * 调整用户信用分。
     *
     * @param dto 信用分调整请求
     * @return 调整后的信用分（0~200）
     */
    @Operation(summary = "调整用户信用分",
            description = "订单完成评价后由订单服务调用，信用分增加；结果自动限制在 0~200 区间")
    @LogOperation("内部接口-调整用户信用分")
    @PostMapping("/credit")
    public Result<Integer> adjustCredit(@Valid @RequestBody CreditAdjustDTO dto) {
        return Result.ok(userService.adjustCredit(dto));
    }
}
