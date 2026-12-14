package com.zlf.gametrade.product.controller;

import com.zlf.gametrade.common.aspect.LogOperation;
import com.zlf.gametrade.common.auth.RequireAdmin;
import com.zlf.gametrade.common.result.Result;
import com.zlf.gametrade.product.dto.GameDTO;
import com.zlf.gametrade.product.service.GameService;
import com.zlf.gametrade.product.vo.GameVO;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 游戏信息接口（商品服务）。
 *
 * <p>列表/详情为公开接口；新增/修改需要管理员权限。</p>
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
@Tag(name = "02-游戏信息", description = "游戏列表/详情（公开）与维护（管理员）")
@RestController
@RequestMapping("/api/games-zlf")
@RequiredArgsConstructor
public class GameController {

    private final GameService gameService;

    @Operation(summary = "查询游戏列表（公开）", description = "普通用户只看到上架游戏，管理员可看到全部；支持分类与关键字过滤")
    @GetMapping
    public Result<List<GameVO>> list(
            @Parameter(description = "分类编号") @RequestParam(value = "categoryId", required = false) Long categoryId,
            @Parameter(description = "游戏名称/发行商关键字") @RequestParam(value = "keyword", required = false) String keyword) {
        return Result.ok(gameService.list(categoryId, keyword));
    }

    @Operation(summary = "查询游戏详情（公开）")
    @GetMapping("/{id}")
    public Result<GameVO> get(
            @Parameter(description = "游戏编号", required = true) @PathVariable("id") Long id) {
        return Result.ok(gameService.get(id));
    }

    @Operation(summary = "新增游戏（管理员）")
    @RequireAdmin
    @LogOperation("新增游戏")
    @PostMapping
    public Result<GameVO> create(@Valid @RequestBody GameDTO dto) {
        return Result.ok(gameService.create(dto));
    }

    @Operation(summary = "修改游戏（管理员）")
    @RequireAdmin
    @LogOperation("修改游戏")
    @PutMapping("/{id}")
    public Result<GameVO> update(
            @Parameter(description = "游戏编号", required = true) @PathVariable("id") Long id,
            @Valid @RequestBody GameDTO dto) {
        return Result.ok(gameService.update(id, dto));
    }
}
