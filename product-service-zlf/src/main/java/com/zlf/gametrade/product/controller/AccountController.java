package com.zlf.gametrade.product.controller;

import com.zlf.gametrade.common.aspect.LogOperation;
import com.zlf.gametrade.common.auth.RequireLogin;
import com.zlf.gametrade.common.result.PageResult;
import com.zlf.gametrade.common.result.Result;
import com.zlf.gametrade.product.dto.AccountCreateDTO;
import com.zlf.gametrade.product.dto.AccountQueryDTO;
import com.zlf.gametrade.product.dto.AccountReportDTO;
import com.zlf.gametrade.product.dto.AccountUpdateDTO;
import com.zlf.gametrade.product.service.AccountService;
import com.zlf.gametrade.product.service.FavoriteService;
import com.zlf.gametrade.product.service.ReportService;
import com.zlf.gametrade.product.vo.AccountDetailVO;
import com.zlf.gametrade.product.vo.AccountListVO;
import com.zlf.gametrade.product.vo.AccountVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

/**
 * 账号商品接口（商品服务，公开 + 卖家操作）。
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
@Tag(name = "03-账号商品（公开与卖家）",
        description = "账号商品发布、检索、详情、修改、删除、上下架、我的商品、收藏、热门、举报")
@RestController
@RequestMapping("/api/accounts-zlf")
@RequiredArgsConstructor
public class AccountController {

    private final AccountService accountService;
    private final FavoriteService favoriteService;
    private final ReportService reportService;

    @Operation(summary = "发布账号商品（登录）",
            description = "先通过用户服务校验卖家有效性；SALE 要求 salePrice>0、RENT 要求 rentPrice>0、BOTH 两者都>0，"
                    + "deposit>=0；外部链接非空必须以 http:// 或 https:// 开头；初始状态 WAIT_AUDIT")
    @RequireLogin
    @LogOperation("发布账号商品")
    @PostMapping
    public Result<AccountVO> publish(@Valid @RequestBody AccountCreateDTO dto) {
        return Result.ok(accountService.publish(dto));
    }

    @Operation(summary = "分页检索账号商品（公开）",
            description = "默认只查询 ON_SALE 且未删除的商品；status 传其他状态时仅管理员或商品本人可查；"
                    + "sortBy 支持 latest / priceAsc / priceDesc / hot（hot 按浏览数+收藏数降序）")
    @GetMapping
    public Result<PageResult<AccountListVO>> page(
            @Parameter(description = "页码，默认 1") @RequestParam(value = "pageNum", required = false, defaultValue = "1") Integer pageNum,
            @Parameter(description = "每页条数，默认 10") @RequestParam(value = "pageSize", required = false, defaultValue = "10") Integer pageSize,
            @Parameter(description = "标题关键字（模糊匹配）") @RequestParam(value = "keyword", required = false) String keyword,
            @Parameter(description = "游戏编号") @RequestParam(value = "gameId", required = false) Long gameId,
            @Parameter(description = "游戏分类编号") @RequestParam(value = "categoryId", required = false) Long categoryId,
            @Parameter(description = "交易类型：SALE / RENT / BOTH") @RequestParam(value = "tradeType", required = false) String tradeType,
            @Parameter(description = "平台") @RequestParam(value = "platform", required = false) String platform,
            @Parameter(description = "最低出售价格") @RequestParam(value = "minPrice", required = false) BigDecimal minPrice,
            @Parameter(description = "最高出售价格") @RequestParam(value = "maxPrice", required = false) BigDecimal maxPrice,
            @Parameter(description = "商品状态，默认 ON_SALE") @RequestParam(value = "status", required = false) String status,
            @Parameter(description = "排序：latest / priceAsc / priceDesc / hot")
            @RequestParam(value = "sortBy", required = false, defaultValue = "latest") String sortBy) {
        AccountQueryDTO query = new AccountQueryDTO();
        query.setPageNum(pageNum);
        query.setPageSize(pageSize);
        query.setKeyword(keyword);
        query.setGameId(gameId);
        query.setCategoryId(categoryId);
        query.setTradeType(tradeType);
        query.setPlatform(platform);
        query.setMinPrice(minPrice);
        query.setMaxPrice(maxPrice);
        query.setStatus(status);
        query.setSortBy(sortBy);
        return Result.ok(accountService.page(query));
    }

    @Operation(summary = "查询我的商品（登录）", description = "分页查询当前登录用户发布的商品，可按状态过滤")
    @RequireLogin
    @GetMapping("/mine")
    public Result<PageResult<AccountListVO>> mine(
            @Parameter(description = "页码，默认 1") @RequestParam(value = "pageNum", required = false, defaultValue = "1") Integer pageNum,
            @Parameter(description = "每页条数，默认 10") @RequestParam(value = "pageSize", required = false, defaultValue = "10") Integer pageSize,
            @Parameter(description = "商品状态") @RequestParam(value = "status", required = false) String status) {
        return Result.ok(accountService.myAccounts(pageNum, pageSize, status));
    }

    @Operation(summary = "热门在售商品（公开）", description = "按浏览数+收藏数降序返回热门在售商品")
    @GetMapping("/hot")
    public Result<List<AccountListVO>> hot(
            @Parameter(description = "返回条数，默认 5") @RequestParam(value = "limit", required = false, defaultValue = "5") Integer limit) {
        return Result.ok(accountService.hot(limit));
    }

    @Operation(summary = "查询账号商品详情（公开）", description = "浏览量 +1；未登录时 favorited 为 null，已登录返回收藏状态")
    @GetMapping("/{id}")
    public Result<AccountDetailVO> detail(
            @Parameter(description = "商品编号", required = true) @PathVariable("id") Long id) {
        return Result.ok(accountService.detail(id));
    }

    @Operation(summary = "修改账号商品（本人）", description = "仅待审核/已下架可修改；修改后重新进入待审核状态")
    @RequireLogin
    @LogOperation("修改账号商品")
    @PutMapping("/{id}")
    public Result<AccountVO> update(
            @Parameter(description = "商品编号", required = true) @PathVariable("id") Long id,
            @Valid @RequestBody AccountUpdateDTO dto) {
        return Result.ok(accountService.update(id, dto));
    }

    @Operation(summary = "删除账号商品（本人，逻辑删除）", description = "仅待审核/已下架的商品可删除")
    @RequireLogin
    @LogOperation("删除账号商品")
    @DeleteMapping("/{id}")
    public Result<Void> delete(
            @Parameter(description = "商品编号", required = true) @PathVariable("id") Long id) {
        accountService.delete(id);
        return Result.ok();
    }

    @Operation(summary = "下架账号商品（本人）", description = "仅 ON_SALE 可下架")
    @RequireLogin
    @LogOperation("下架账号商品")
    @PutMapping("/{id}/offline")
    public Result<Void> offline(
            @Parameter(description = "商品编号", required = true) @PathVariable("id") Long id) {
        accountService.offline(id);
        return Result.ok();
    }

    @Operation(summary = "重新上架账号商品（本人）", description = "仅 OFFLINE 且审核通过（auditStatus=PASS）可重新上架")
    @RequireLogin
    @LogOperation("重新上架账号商品")
    @PutMapping("/{id}/online")
    public Result<Void> online(
            @Parameter(description = "商品编号", required = true) @PathVariable("id") Long id) {
        accountService.online(id);
        return Result.ok();
    }

    @Operation(summary = "收藏账号商品（登录）", description = "已收藏返回 2009；成功时 favorite_count+1，返回最新收藏数")
    @RequireLogin
    @LogOperation("收藏账号商品")
    @PostMapping("/{id}/favorite")
    public Result<Integer> favorite(
            @Parameter(description = "商品编号", required = true) @PathVariable("id") Long id) {
        return Result.ok(favoriteService.favorite(id));
    }

    @Operation(summary = "取消收藏账号商品（登录）", description = "取消收藏时 favorite_count-1，返回最新收藏数")
    @RequireLogin
    @LogOperation("取消收藏账号商品")
    @DeleteMapping("/{id}/favorite")
    public Result<Integer> unfavorite(
            @Parameter(description = "商品编号", required = true) @PathVariable("id") Long id) {
        return Result.ok(favoriteService.unfavorite(id));
    }

    @Operation(summary = "举报账号商品（登录）", description = "同一用户对同一商品只能举报一次（2010）")
    @RequireLogin
    @LogOperation("举报账号商品")
    @PostMapping("/{id}/report")
    public Result<Void> report(
            @Parameter(description = "商品编号", required = true) @PathVariable("id") Long id,
            @Valid @RequestBody AccountReportDTO dto) {
        reportService.report(id, dto);
        return Result.ok();
    }
}
