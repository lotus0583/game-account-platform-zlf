package com.zlf.gametrade.product.controller;

import com.zlf.gametrade.common.auth.RequireLogin;
import com.zlf.gametrade.common.result.PageResult;
import com.zlf.gametrade.common.result.Result;
import com.zlf.gametrade.product.service.FavoriteService;
import com.zlf.gametrade.product.vo.AccountListVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 我的收藏接口（商品服务，扩展功能）。
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
@Tag(name = "05-我的收藏", description = "当前登录用户收藏的商品列表")
@RestController
@RequestMapping("/api/favorites-zlf")
@RequiredArgsConstructor
public class FavoriteController {

    private final FavoriteService favoriteService;

    @Operation(summary = "分页查询我的收藏商品（登录）", description = "JOIN 收藏表与商品表，过滤已删除/已下架商品")
    @RequireLogin
    @GetMapping
    public Result<PageResult<AccountListVO>> myFavorites(
            @Parameter(description = "页码，默认 1") @RequestParam(value = "pageNum", required = false, defaultValue = "1") Integer pageNum,
            @Parameter(description = "每页条数，默认 10") @RequestParam(value = "pageSize", required = false, defaultValue = "10") Integer pageSize) {
        return Result.ok(favoriteService.myFavorites(pageNum, pageSize));
    }
}
