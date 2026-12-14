package com.zlf.gametrade.product.controller;

import com.zlf.gametrade.common.aspect.LogOperation;
import com.zlf.gametrade.common.auth.RequireAdmin;
import com.zlf.gametrade.common.result.PageResult;
import com.zlf.gametrade.common.result.Result;
import com.zlf.gametrade.product.dto.AccountAuditDTO;
import com.zlf.gametrade.product.dto.ReportHandleDTO;
import com.zlf.gametrade.product.service.AccountService;
import com.zlf.gametrade.product.service.ReportService;
import com.zlf.gametrade.product.vo.AccountStatisticsVO;
import com.zlf.gametrade.product.vo.ReportVO;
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
 * 账号商品管理接口（商品服务，管理员）：审核、统计、举报列表与处理。
 *
 * <p>项目：game-account-platform-zlf　|　作者：zlf　|　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
@Tag(name = "04-账号审核/统计/举报（管理员）", description = "账号商品审核、统计、举报列表与处理")
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AdminAccountController {

    private final AccountService accountService;
    private final ReportService reportService;

    @Operation(summary = "审核账号商品（管理员）",
            description = "仅 WAIT_AUDIT 可审核：pass=true → ON_SALE + auditStatus=PASS；pass=false → 保持 WAIT_AUDIT + auditStatus=REJECT")
    @RequireAdmin
    @LogOperation("审核账号商品")
    @PutMapping("/accounts-zlf/{id}/audit")
    public Result<Void> audit(
            @Parameter(description = "商品编号", required = true) @PathVariable("id") Long id,
            @Valid @RequestBody AccountAuditDTO dto) {
        accountService.audit(id, dto);
        return Result.ok();
    }

    @Operation(summary = "账号商品统计（管理员）", description = "SQL 聚合：总数、各状态数量、今日发布、总浏览量、总收藏量、各游戏在售数量")
    @RequireAdmin
    @GetMapping("/accounts-zlf/statistics")
    public Result<AccountStatisticsVO> statistics() {
        return Result.ok(accountService.statistics());
    }

    @Operation(summary = "分页查询举报列表（管理员）")
    @RequireAdmin
    @GetMapping("/reports-zlf")
    public Result<PageResult<ReportVO>> reports(
            @Parameter(description = "页码，默认 1") @RequestParam(value = "pageNum", required = false, defaultValue = "1") Integer pageNum,
            @Parameter(description = "每页条数，默认 10") @RequestParam(value = "pageSize", required = false, defaultValue = "10") Integer pageSize,
            @Parameter(description = "处理状态：PENDING / HANDLED") @RequestParam(value = "status", required = false) String status) {
        return Result.ok(reportService.page(pageNum, pageSize, status));
    }

    @Operation(summary = "处理举报（管理员）", description = "处理成功置 status=HANDLED，写入 handle_remark 与 handled_time")
    @RequireAdmin
    @LogOperation("处理举报")
    @PutMapping("/reports-zlf/{id}/handle")
    public Result<Void> handle(
            @Parameter(description = "举报编号", required = true) @PathVariable("id") Long id,
            @Valid @RequestBody ReportHandleDTO dto) {
        reportService.handle(id, dto);
        return Result.ok();
    }
}
