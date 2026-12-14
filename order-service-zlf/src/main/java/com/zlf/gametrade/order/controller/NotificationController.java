package com.zlf.gametrade.order.controller;

import com.zlf.gametrade.common.aspect.LogOperation;
import com.zlf.gametrade.common.auth.RequireLogin;
import com.zlf.gametrade.common.result.PageResult;
import com.zlf.gametrade.common.result.Result;
import com.zlf.gametrade.order.service.NotificationService;
import com.zlf.gametrade.order.vo.NotificationVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 站内通知接口（仅本人数据）。
 *
 * <p>项目：game-account-platform-zlf　作者：zlf　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
@Tag(name = "03-站内通知接口", description = "订单相关站内通知查询与已读标记（作者：zlf，案例：WEFW-XYES）")
@RestController
@RequestMapping("/api/notifications-zlf")
@RequireLogin
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @Operation(summary = "我的站内通知分页", description = "仅返回本人的通知，可按已读标记过滤（readFlag=0 未读 / 1 已读）")
    @GetMapping
    public Result<PageResult<NotificationVO>> pageNotifications(
            @Parameter(description = "页码", example = "1") @RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
            @Parameter(description = "每页条数", example = "10") @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize,
            @Parameter(description = "是否已读：0 未读 / 1 已读，不传表示全部", example = "0")
            @RequestParam(value = "readFlag", required = false) Integer readFlag) {
        return Result.ok(notificationService.pageNotifications(pageNum, pageSize, readFlag));
    }

    @Operation(summary = "标记通知已读", description = "只能标记本人的站内通知；重复标记为幂等操作")
    @LogOperation("标记站内通知已读")
    @PutMapping("/{id}/read")
    public Result<Void> markRead(
            @Parameter(description = "通知编号", example = "1") @PathVariable("id") Long id) {
        notificationService.markRead(id);
        return Result.ok();
    }

    @Operation(summary = "全部标记已读", description = "将本人全部未读通知标记为已读，返回本次标记数量")
    @LogOperation("全部站内通知标记已读")
    @PutMapping("/read-all")
    public Result<Integer> markAllRead() {
        return Result.ok(notificationService.markAllRead());
    }
}
