package com.zlf.gametrade.order.controller;

import com.zlf.gametrade.common.aspect.LogOperation;
import com.zlf.gametrade.common.auth.RequireLogin;
import com.zlf.gametrade.common.result.PageResult;
import com.zlf.gametrade.common.result.Result;
import com.zlf.gametrade.order.dto.OrderCancelDTO;
import com.zlf.gametrade.order.dto.OrderCreateDTO;
import com.zlf.gametrade.order.dto.OrderPayDTO;
import com.zlf.gametrade.order.dto.OrderReviewDTO;
import com.zlf.gametrade.order.service.OrderService;
import com.zlf.gametrade.order.vo.OrderDetailVO;
import com.zlf.gametrade.order.vo.OrderLogVO;
import com.zlf.gametrade.order.vo.OrderVO;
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
 * 订单接口（下单、详情、分页、支付、取消、确认、评价、操作日志）。
 *
 * <p>项目：game-account-platform-zlf　作者：zlf　案例：WEFW-XYES</p>
 *
 * @author zlf
 */
@Tag(name = "01-订单接口", description = "购买/租赁下单、模拟支付、取消与确认、评价、订单详情与操作日志（作者：zlf，案例：WEFW-XYES）")
@RestController
@RequestMapping("/api/orders-zlf")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @Operation(summary = "创建订单", description = "购买/租赁账号商品：校验买家与商品、服务端计算金额、锁定商品后落库，保存失败自动解锁补偿")
    @RequireLogin
    @LogOperation("创建订单（购买/租赁游戏账号）")
    @PostMapping
    public Result<OrderVO> createOrder(@Valid @RequestBody OrderCreateDTO dto) {
        return Result.ok(orderService.createOrder(dto));
    }

    @Operation(summary = "订单详情", description = "仅买家/卖家/管理员可见，返回订单快照、操作日志和是否已评价")
    @RequireLogin
    @GetMapping("/{id}")
    public Result<OrderDetailVO> getOrderDetail(
            @Parameter(description = "订单主键", example = "1") @PathVariable("id") Long id) {
        return Result.ok(orderService.getOrderDetail(id));
    }

    @Operation(summary = "我的订单分页查询", description = "role 支持 BUYER/SELLER/ALL（默认 ALL，按当前用户过滤），可按状态与关键字过滤")
    @RequireLogin
    @GetMapping
    public Result<PageResult<OrderVO>> pageOrders(
            @Parameter(description = "页码", example = "1") @RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
            @Parameter(description = "每页条数", example = "10") @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize,
            @Parameter(description = "查询角色：BUYER 我买到的 / SELLER 我卖出的 / ALL 全部（默认）", example = "ALL")
            @RequestParam(value = "role", required = false) String role,
            @Parameter(description = "订单状态", example = "PENDING_PAYMENT")
            @RequestParam(value = "status", required = false) String status,
            @Parameter(description = "关键字（订单号或账号标题模糊匹配）", example = "王者荣耀")
            @RequestParam(value = "keyword", required = false) String keyword) {
        return Result.ok(orderService.pageOrders(pageNum, pageSize, role, status, keyword));
    }

    @Operation(summary = "模拟支付", description = "仅买家本人、仅待付款订单；支付方式默认 MOCK")
    @RequireLogin
    @LogOperation("模拟支付订单")
    @PutMapping("/{id}/pay")
    public Result<Void> payOrder(
            @Parameter(description = "订单主键", example = "1") @PathVariable("id") Long id,
            @RequestBody(required = false) OrderPayDTO dto) {
        orderService.payOrder(id, dto);
        return Result.ok();
    }

    @Operation(summary = "取消订单", description = "买家或卖家可取消待付款/已付款订单，取消时调用商品服务解锁账号")
    @RequireLogin
    @LogOperation("取消订单")
    @PutMapping("/{id}/cancel")
    public Result<Void> cancelOrder(
            @Parameter(description = "订单主键", example = "1") @PathVariable("id") Long id,
            @Valid @RequestBody(required = false) OrderCancelDTO dto) {
        orderService.cancelOrder(id, dto);
        return Result.ok();
    }

    @Operation(summary = "确认交易", description = "买家或卖家确认交易完成：SALE 商品售出（SOLD）、RENT 商品解锁恢复在售（ON_SALE）")
    @RequireLogin
    @LogOperation("确认交易完成")
    @PutMapping("/{id}/confirm")
    public Result<Void> confirmOrder(
            @Parameter(description = "订单主键", example = "1") @PathVariable("id") Long id) {
        orderService.confirmOrder(id);
        return Result.ok();
    }

    @Operation(summary = "订单评价", description = "仅买家、仅已完成订单、一单一评；评价后 +2 卖家信用分并同步账号评分")
    @RequireLogin
    @LogOperation("评价订单")
    @PostMapping("/{id}/review")
    public Result<Void> reviewOrder(
            @Parameter(description = "订单主键", example = "1") @PathVariable("id") Long id,
            @Valid @RequestBody OrderReviewDTO dto) {
        orderService.reviewOrder(id, dto);
        return Result.ok();
    }

    @Operation(summary = "订单操作日志", description = "仅买家/卖家/管理员可见，按时间升序返回状态流转与补偿记录")
    @RequireLogin
    @GetMapping("/{id}/logs")
    public Result<List<OrderLogVO>> listOrderLogs(
            @Parameter(description = "订单主键", example = "1") @PathVariable("id") Long id) {
        return Result.ok(orderService.listOrderLogs(id));
    }
}
