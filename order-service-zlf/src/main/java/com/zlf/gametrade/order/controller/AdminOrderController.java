package com.zlf.gametrade.order.controller;

import com.zlf.gametrade.common.aspect.LogOperation;
import com.zlf.gametrade.common.auth.RequireAdmin;
import com.zlf.gametrade.common.result.Result;
import com.zlf.gametrade.order.service.OrderService;
import com.zlf.gametrade.order.vo.OrderStatisticsVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理员订单接口（订单统计）。
 *
 * <p>项目：game-account-platform-zlf　作者：zlf　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
@Tag(name = "02-订单管理接口", description = "管理员订单统计（作者：zlf，案例：WEFW-XYES）")
@RestController
@RequestMapping("/api/orders-zlf")
@RequiredArgsConstructor
public class AdminOrderController {

    private final OrderService orderService;

    @Operation(summary = "订单统计", description = "订单总数、各状态数量、已完成金额合计、今日订单数与今日成交金额")
    @RequireAdmin
    @LogOperation("查看订单统计")
    @GetMapping("/statistics")
    public Result<OrderStatisticsVO> statistics() {
        return Result.ok(orderService.statistics());
    }
}
